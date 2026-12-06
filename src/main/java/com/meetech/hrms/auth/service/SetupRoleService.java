package com.meetech.hrms.auth.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import com.meetech.hrms.auth.dto.AppPageResponse;
import com.meetech.hrms.auth.dto.SetupRoleDetailResponse;
import com.meetech.hrms.auth.dto.SetupRoleOptionResponse;
import com.meetech.hrms.auth.dto.SetupRoleRequest;
import com.meetech.hrms.auth.dto.SetupRoleSummaryResponse;
import com.meetech.hrms.auth.entity.AppPage;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.SetupRolePage;
import com.meetech.hrms.auth.mapper.AccessMapper;
import com.meetech.hrms.auth.repository.AppPageRepository;
import com.meetech.hrms.auth.repository.SetupRolePageRepository;
import com.meetech.hrms.auth.repository.SetupRoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Setup → Roles: the Setup roles (one per account) – which pages of the software an account may reach
 * and whether it may open Setup. Changes apply to every account with the role on its next request.
 *
 * <p>Rules:
 * <ul>
 *   <li>Administrator always has every page and Setup – it can't be edited or deleted.</li>
 *   <li>Built-in roles (Administrator, Standard User) can't be deleted; a role still held by any
 *       account can't be deleted either.</li>
 *   <li>Nobody removes Setup from their own Setup role, and at least one active account with Setup
 *       access must remain.</li>
 *   <li>Names are unique, ignoring case.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SetupRoleService {

    private static final int CODE_MAX_LENGTH = 40;

    private final SetupRoleRepository setupRoleRepository;
    private final SetupRolePageRepository setupRolePageRepository;
    private final AppPageRepository appPageRepository;
    private final UserRepository userRepository;
    private final PermissionService permissionService;
    private final AccessMapper accessMapper;
    private final EntityManager entityManager;

    // ------------------------------------------------------------------ reading

    public List<SetupRoleOptionResponse> options() {
        return sortedRoles().stream().map(accessMapper::toSetupRoleOption).toList();
    }

    /** The page catalogue, in sidebar order. */
    public List<AppPageResponse> pages() {
        return appPageRepository.findAllByOrderBySortOrderAsc().stream().map(accessMapper::toAppPage).toList();
    }

    public List<SetupRoleSummaryResponse> list() {
        Map<Long, Long> pageCounts = counts(setupRolePageRepository.countPerSetupRole());
        Map<Long, Long> userCounts = counts(userRepository.countPerSetupRole());
        long allPages = appPageRepository.count();
        return sortedRoles().stream()
                .map(role -> accessMapper.toSetupRoleSummary(role,
                        role.allowsEveryPage() ? allPages : pageCounts.getOrDefault(role.getId(), 0L),
                        userCounts.getOrDefault(role.getId(), 0L)))
                .toList();
    }

    public SetupRoleDetailResponse get(Long id) {
        SetupRole role = find(id);
        List<String> pages = role.allowsEveryPage()
                ? appPageRepository.findAllByOrderBySortOrderAsc().stream().map(AppPage::getCode).toList()
                : setupRolePageRepository.findBySetupRoleIdWithPage(id).stream()
                        .sorted(Comparator.comparingInt(srp -> srp.getPage().getSortOrder()))
                        .map(srp -> srp.getPage().getCode())
                        .toList();
        return accessMapper.toSetupRoleDetail(role, pages, userRepository.countBySetupRoleId(id));
    }

    // ------------------------------------------------------------------ changing

    @Transactional
    public SetupRoleDetailResponse create(SetupRoleRequest request, Long actorUserId) {
        String name = request.name().trim();
        if (setupRoleRepository.existsByNameIgnoreCase(name)) {
            throw nameTaken();
        }
        Map<String, AppPage> pages = pagesFor(request.pages());
        SetupRole role = setupRoleRepository.save(
                new SetupRole(uniqueCode(name), name, blankToNull(request.description()), request.setupAccess()));
        pages.values().forEach(page -> setupRolePageRepository.save(new SetupRolePage(role, page)));
        log.info("Setup role created: id={}, actorUserId={}, setupAccess={}, pages={}",
                role.getId(), actorUserId, role.isSetupAccess(), pages.size());
        entityManager.flush();
        return get(role.getId());
    }

    @Transactional
    public SetupRoleDetailResponse update(Long id, SetupRoleRequest request, Long actorUserId) {
        SetupRole role = find(id);
        if (role.allowsEveryPage()) {
            throw new BusinessException(ErrorCode.SETUP_ROLE_LOCKED, null);
        }
        if (request.version() == null) {
            throw invalid("version", "version is required when updating");
        }
        if (!Objects.equals(role.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(SetupRole.class, id);
        }
        String name = request.name().trim();
        if (setupRoleRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw nameTaken();
        }
        Map<String, AppPage> wanted = pagesFor(request.pages());
        if (role.isSetupAccess() && !request.setupAccess()) {
            checkCanRemoveSetupAccess(role, actorUserId);
        }

        role.setName(name);
        role.setDescription(blankToNull(request.description()));
        role.setSetupAccess(request.setupAccess());

        Map<String, SetupRolePage> current = new HashMap<>();
        setupRolePageRepository.findBySetupRoleIdWithPage(id).forEach(srp -> current.put(srp.getPage().getCode(), srp));
        current.forEach((code, srp) -> {
            if (!wanted.containsKey(code)) {
                srp.softDelete();
            }
        });
        setupRolePageRepository.flush();     // soft-deletes first, so re-adds don't hit the unique index
        wanted.forEach((code, page) -> {
            if (!current.containsKey(code)) {
                setupRolePageRepository.save(new SetupRolePage(role, page));
            }
        });
        entityManager.flush();
        if (Objects.equals(role.getVersion(), request.version())) {
            // Only page rows changed: bump the role's version now, so the response carries the new one
            entityManager.lock(role, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        }
        permissionService.evictAllAfterCommit();
        log.info("Setup role updated: id={}, actorUserId={}, setupAccess={}, pages={}",
                id, actorUserId, request.setupAccess(), wanted.size());
        return get(id);
    }

    /** Soft-deletes a custom role that no account holds. */
    @Transactional
    public void delete(Long id, Long actorUserId) {
        SetupRole role = find(id);
        if (role.isSystem()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    role.getName() + " is a built-in role and can't be deleted.");
        }
        long holders = userRepository.countBySetupRoleId(id);
        if (holders > 0) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, holders == 1
                    ? "1 user has this role. Give them another Setup role first."
                    : holders + " users have this role. Give them another Setup role first.");
        }
        setupRolePageRepository.findBySetupRoleIdWithPage(id).forEach(SetupRolePage::softDelete);
        role.softDelete();
        log.info("Setup role deleted: id={}, actorUserId={}", id, actorUserId);
    }

    // ------------------------------------------------------------------ rules

    /** Package-private for unit tests. */
    void checkCanRemoveSetupAccess(SetupRole role, Long actorUserId) {
        boolean ownRole = userRepository.findById(actorUserId)
                .map(actor -> role.getId().equals(actor.getSetupRoleId()))
                .orElse(false);
        if (ownRole) {
            throw new BusinessException(ErrorCode.ROLE_CHANGE_NOT_ALLOWED,
                    "You can't remove Setup access from your own Setup role.");
        }
        if (userRepository.countActiveWithSetupAccessOutside(role.getId()) == 0) {
            throw new BusinessException(ErrorCode.LAST_SETUP_ADMIN, null);
        }
    }

    /** The requested pages, all of which must exist. */
    private Map<String, AppPage> pagesFor(Set<String> codes) {
        Map<String, AppPage> pages = appPageRepository.findByCodeIn(codes).stream()
                .collect(Collectors.toMap(AppPage::getCode, Function.identity()));
        codes.stream().filter(code -> !pages.containsKey(code)).findFirst()
                .ifPresent(unknown -> {
                    throw invalid("pages", "Unknown page: " + unknown);
                });
        return pages;
    }

    /** "Payroll Team" → PAYROLL_TEAM (or PAYROLL_TEAM_2 if taken). Codes are internal, never shown. */
    static String codeFrom(String name) {
        String code = name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        code = code.isEmpty() ? "ROLE" : code;
        return code.length() > CODE_MAX_LENGTH - 4 ? code.substring(0, CODE_MAX_LENGTH - 4) : code;
    }

    private String uniqueCode(String name) {
        String base = codeFrom(name);
        String code = base;
        for (int n = 2; setupRoleRepository.existsByCode(code); n++) {
            code = base + "_" + n;
        }
        return code;
    }

    private List<SetupRole> sortedRoles() {
        return setupRoleRepository.findAll().stream()
                .sorted(Comparator.comparingInt(SetupRole::getSortOrder).thenComparing(SetupRole::getName))
                .toList();
    }

    private SetupRole find(Long id) {
        return setupRoleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Setup role", id));
    }

    private static Map<Long, Long> counts(List<Object[]> rows) {
        return rows.stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ValidationException nameTaken() {
        return invalid("name", "Another Setup role already has this name.");
    }

    private static ValidationException invalid(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }
}
