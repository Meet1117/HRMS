package com.meetech.hrms.auth.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.meetech.hrms.auth.dto.PasswordEmailResponse;
import com.meetech.hrms.auth.dto.UserAccountRequest;
import com.meetech.hrms.auth.dto.UserAccountResponse;
import com.meetech.hrms.auth.dto.UserAccountStatus;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;
import com.meetech.hrms.auth.mapper.AccessMapper;
import com.meetech.hrms.auth.repository.PasswordHistoryRepository;
import com.meetech.hrms.auth.repository.PasswordResetTokenRepository;
import com.meetech.hrms.auth.repository.RoleRepository;
import com.meetech.hrms.auth.repository.SetupRoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository.UserRoleCode;
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ResourceNotFoundException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.common.security.UserSessionManager;
import com.meetech.hrms.common.util.EmployeeLookup;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Setup → Users: create, edit, (de)activate, unlock and invite user accounts, and give each its
 * Setup role (one) and software roles (several). Every endpoint needs {@code setup.access}.
 *
 * <p>Rules:
 * <ul>
 *   <li>Everyone always keeps the software role EMPLOYEE.</li>
 *   <li>Nobody changes their own Setup role or software roles, or deactivates themselves.</li>
 *   <li>The last active Super Admin can't lose the role or be deactivated.</li>
 *   <li>The last active account with Setup access can't lose it or be deactivated.</li>
 *   <li>Usernames are unique (ignoring case); they are what people sign in with. Emails may be shared:
 *       one person can hold several accounts, and their mails go to the same address.</li>
 * </ul>
 * New accounts get an email with a link to choose their password (valid 72 hours).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SetupUserService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordHistoryRepository passwordHistoryRepository;
    private final RoleRepository roleRepository;
    private final SetupRoleRepository setupRoleRepository;
    private final PermissionService permissionService;
    private final PasswordService passwordService;
    private final PasswordResetService passwordResetService;
    private final AccountLockPolicy accountLockPolicy;
    private final UserSessionManager userSessionManager;
    private final AccessMapper accessMapper;
    private final EmployeeLookup employeeLookup;
    private final Clock clock;

    // ------------------------------------------------------------------ reading

    /**
     * @param search      part of the name, username or email
     * @param status      only accounts in this state (null = all)
     * @param setupRoleId only accounts with this Setup role (null = all)
     */
    public Page<UserAccountResponse> list(String search, UserAccountStatus status, Long setupRoleId,
                                          Pageable pageable) {
        Page<User> users = userRepository.findAll(matching(search, status, setupRoleId, Instant.now(clock)), pageable);
        Map<Long, List<String>> rolesByUser = users.isEmpty() ? Map.of() : userRoleRepository
                .findRoleCodesByUserIds(users.map(User::getId).getContent()).stream()
                .collect(Collectors.groupingBy(UserRoleCode::userId,
                        Collectors.mapping(UserRoleCode::roleCode, Collectors.toList())));
        Map<Long, SetupRole> setupRoles = setupRoleRepository.findAll().stream()
                .collect(Collectors.toMap(SetupRole::getId, Function.identity()));
        Map<Long, String> employees = employeeLookup.labels(users.stream()
                .map(User::getEmployeeId).filter(Objects::nonNull).toList());
        return users.map(user -> accessMapper.toUserAccount(user, setupRoles.get(user.getSetupRoleId()), statusOf(user),
                rolesByUser.getOrDefault(user.getId(), List.of()),
                user.getEmployeeId() == null ? null : employees.get(user.getEmployeeId())));
    }

    public UserAccountResponse get(Long id) {
        return toResponse(find(id));
    }

    // ------------------------------------------------------------------ changing

    @Transactional
    public UserAccountResponse create(UserAccountRequest request, Long actorUserId) {
        String username = User.normalize(request.username());
        String email = User.normalize(request.email());
        checkUnique(username, null);
        SetupRole setupRole = setupRole(request.setupRoleId());
        Map<String, Role> roles = softwareRoles(request.roles());

        User user = new User(username, email, request.firstName(), request.lastName(),
                passwordService.hash(UserAccountService.randomSecret()));
        user.setPhone(blankToNull(request.phone()));
        user.setSetupRoleId(setupRole.getId());
        user.setMustChangePassword(false);           // they choose their own password through the link
        User saved = userRepository.save(user);
        roles.values().forEach(role -> userRoleRepository.save(new UserRole(saved, role)));
        passwordResetService.sendWelcomeInvite(saved);
        permissionService.evictAllAfterCommit();
        log.info("User account created: userId={}, actorUserId={}, setupRoleId={}, roles={}",
                saved.getId(), actorUserId, setupRole.getId(), roles.keySet());
        return toResponse(saved, setupRole, List.copyOf(roles.keySet()));
    }

    @Transactional
    public UserAccountResponse update(Long id, UserAccountRequest request, Long actorUserId) {
        User user = find(id);
        if (request.version() == null) {
            throw invalid("version", "version is required when updating");
        }
        if (!Objects.equals(user.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(User.class, id);
        }
        String username = User.normalize(request.username());
        String email = User.normalize(request.email());
        checkUnique(username, id);
        SetupRole newSetupRole = setupRole(request.setupRoleId());
        Map<String, Role> wanted = softwareRoles(request.roles());

        List<UserRole> current = userRoleRepository.findByUserIdWithRole(id);
        Set<String> currentCodes = current.stream().map(ur -> ur.getRole().getCode()).collect(Collectors.toSet());
        boolean setupRoleChanges = !newSetupRole.getId().equals(user.getSetupRoleId());
        boolean rolesChange = !currentCodes.equals(wanted.keySet());
        if (id.equals(actorUserId) && (setupRoleChanges || rolesChange)) {
            throw new BusinessException(ErrorCode.ROLE_CHANGE_NOT_ALLOWED, "You can't change your own roles.");
        }
        if (currentCodes.contains(Role.SUPER_ADMIN) && !wanted.containsKey(Role.SUPER_ADMIN) && user.isActive()) {
            checkNotLastSuperAdmin();
        }
        if (setupRoleChanges && user.isActive() && !newSetupRole.grantsSetupAccess()) {
            checkNotLastSetupAdmin(user);
        }

        user.rename(request.firstName(), request.lastName());
        user.setPhone(blankToNull(request.phone()));
        user.changeUsername(username);
        if (!email.equals(user.getEmail())) {
            user.changeEmail(email);
        }
        user.setSetupRoleId(newSetupRole.getId());
        if (rolesChange) {
            current.stream().filter(ur -> !wanted.containsKey(ur.getRole().getCode())).forEach(UserRole::softDelete);
            userRoleRepository.flush();     // soft-deletes first, so re-grants don't hit the unique index
            wanted.forEach((code, role) -> {
                if (!currentCodes.contains(code)) {
                    userRoleRepository.save(new UserRole(user, role));
                }
            });
        }
        if (setupRoleChanges || rolesChange) {
            permissionService.evictAllAfterCommit();
        }
        User saved = userRepository.saveAndFlush(user);
        log.info("User account updated: userId={}, actorUserId={}, setupRoleChanged={}, rolesChanged={}",
                id, actorUserId, setupRoleChanges, rolesChange);
        return toResponse(saved, newSetupRole, List.copyOf(wanted.keySet()));
    }

    /** Deactivated accounts can't sign in and are signed out everywhere right away. */
    @Transactional
    public UserAccountResponse setActive(Long id, boolean active, Long actorUserId) {
        User user = find(id);
        if (user.isActive() == active) {
            return toResponse(user);
        }
        if (!active) {
            if (id.equals(actorUserId)) {
                throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                        "You can't deactivate your own account.");
            }
            Set<String> roles = Set.copyOf(userRoleRepository.findRoleCodesByUserId(id));
            if (roles.contains(Role.SUPER_ADMIN)) {
                checkNotLastSuperAdmin();
            }
            if (setupRole(user.getSetupRoleId()).grantsSetupAccess()) {
                checkNotLastSetupAdmin(user);
            }
        }
        user.setActive(active);
        User saved = userRepository.saveAndFlush(user);
        if (!active) {
            userSessionManager.expireAllSessions(id);
        }
        log.info("User account {}: userId={}, actorUserId={}", active ? "activated" : "deactivated", id, actorUserId);
        return toResponse(saved);
    }

    @Transactional
    public UserAccountResponse unlock(Long id, Long actorUserId) {
        User user = find(id);
        accountLockPolicy.unlock(user);
        User saved = userRepository.saveAndFlush(user);
        log.info("User account unlocked: userId={}, actorUserId={}", id, actorUserId);
        return toResponse(saved);
    }

    /**
     * Emails a password link (older links stop working): the welcome invitation if the person never
     * chose a password, otherwise a "reset your password" link.
     */
    @Transactional
    public PasswordEmailResponse sendPasswordEmail(Long id, Long actorUserId) {
        User user = find(id);
        if (!user.isActive()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "This account is deactivated.");
        }
        boolean invited = user.getPasswordChangedAt() == null && user.getLastLoginAt() == null;
        if (invited) {
            passwordResetService.sendWelcomeInvite(user);
        } else {
            passwordResetService.sendResetLink(user);
        }
        log.info("Password email sent: userId={}, actorUserId={}, invitation={}", id, actorUserId, invited);
        return new PasswordEmailResponse(invited ? PasswordEmailResponse.INVITATION : PasswordEmailResponse.RESET,
                user.getEmail());
    }

    /**
     * Deletes the account for good (hard delete – an exception to the soft-delete rule, asked for on
     * 06-Dec-2026): the account, its roles, password links and password history. Its sign-in logs stay
     * (username and name snapshots). The person is signed out everywhere. Same lock-out guards as
     * deactivating: not yourself, not the last active Super Admin or account with Setup access.
     */
    @Transactional
    public void delete(Long id, Long actorUserId) {
        User user = find(id);
        if (id.equals(actorUserId)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "You can't delete your own account.");
        }
        if (user.isActive()) {
            if (userRoleRepository.findRoleCodesByUserId(id).contains(Role.SUPER_ADMIN)) {
                checkNotLastSuperAdmin();
            }
            checkNotLastSetupAdmin(user);
        }
        userSessionManager.expireAllSessions(id);
        userRoleRepository.deleteAllOfUser(id);
        passwordResetTokenRepository.deleteAllOfUser(id);
        passwordHistoryRepository.deleteAllOfUser(id);
        userRepository.hardDelete(id);
        permissionService.evictAllAfterCommit();
        log.info("User account deleted permanently: userId={}, actorUserId={}", id, actorUserId);
    }

    // ------------------------------------------------------------------ rules

    private void checkUnique(String username, Long id) {
        boolean taken = id == null
                ? userRepository.existsByUsername(username)
                : userRepository.existsByUsernameAndIdNot(username, id);
        if (taken) {
            throw invalid("username", "Another account already uses this username.");
        }
    }

    /** Called before an active Super Admin loses the role or is deactivated. */
    private void checkNotLastSuperAdmin() {
        if (userRoleRepository.countActiveUsersWithRole(Role.SUPER_ADMIN) <= 1) {
            throw new BusinessException(ErrorCode.LAST_SUPER_ADMIN, null);
        }
    }

    private void checkNotLastSetupAdmin(User user) {
        if (setupRole(user.getSetupRoleId()).grantsSetupAccess() && userRepository.countActiveWithSetupAccess() <= 1) {
            throw new BusinessException(ErrorCode.LAST_SETUP_ADMIN, null);
        }
    }

    /** The requested software roles (codes, any case) plus EMPLOYEE, all of which must exist. */
    private Map<String, Role> softwareRoles(Set<String> codes) {
        Set<String> wanted = codes.stream()
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toCollection(HashSet::new));
        wanted.add(Role.EMPLOYEE);                                  // everyone is an employee first
        Map<String, Role> roles = roleRepository.findByCodeIn(wanted).stream()
                .collect(Collectors.toMap(Role::getCode, Function.identity()));
        wanted.stream().filter(code -> !roles.containsKey(code)).findFirst()
                .ifPresent(unknown -> {
                    throw invalid("roles", "Unknown role: " + unknown);
                });
        return roles;
    }

    private SetupRole setupRole(Long id) {
        return setupRoleRepository.findById(id)
                .orElseThrow(() -> invalid("setupRoleId", "Choose a Setup role."));
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    // ------------------------------------------------------------------ mapping

    private UserAccountResponse toResponse(User user) {
        return toResponse(user, setupRoleRepository.findById(user.getSetupRoleId()).orElse(null),
                userRoleRepository.findRoleCodesByUserId(user.getId()));
    }

    private UserAccountResponse toResponse(User user, SetupRole setupRole, List<String> roles) {
        String employee = user.getEmployeeId() == null ? null
                : employeeLookup.labels(List.of(user.getEmployeeId())).get(user.getEmployeeId());
        return accessMapper.toUserAccount(user, setupRole, statusOf(user), roles, employee);
    }

    UserAccountStatus statusOf(User user) {
        if (!user.isActive()) {
            return UserAccountStatus.INACTIVE;
        }
        if (accountLockPolicy.isLocked(user)) {
            return UserAccountStatus.LOCKED;
        }
        if (user.getPasswordChangedAt() == null && user.getLastLoginAt() == null) {
            return UserAccountStatus.INVITED;
        }
        return UserAccountStatus.ACTIVE;
    }

    /** Same states as {@link #statusOf}, as a query (search on name, username or email). */
    static Specification<User> matching(String search, UserAccountStatus status, Long setupRoleId, Instant now) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("displayName")), pattern, '\\'),
                        cb.like(root.<String>get("username"), pattern, '\\'),
                        cb.like(root.<String>get("email"), pattern, '\\')));
            }
            if (setupRoleId != null) {
                predicates.add(cb.equal(root.get("setupRoleId"), setupRoleId));
            }
            if (status != null) {
                var lockedUntil = root.<Instant>get("lockedUntil");
                Predicate locked = cb.greaterThan(lockedUntil, now);
                Predicate notLocked = cb.or(cb.isNull(lockedUntil), cb.lessThanOrEqualTo(lockedUntil, now));
                Predicate invited = cb.and(cb.isNull(root.get("passwordChangedAt")),
                        cb.isNull(root.get("lastLoginAt")));
                Predicate active = cb.isTrue(root.<Boolean>get("active"));
                predicates.add(switch (status) {
                    case INACTIVE -> cb.isFalse(root.<Boolean>get("active"));
                    case LOCKED -> cb.and(active, locked);
                    case INVITED -> cb.and(active, notLocked, invited);
                    case ACTIVE -> cb.and(active, notLocked, cb.not(invited));
                });
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ValidationException invalid(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }
}
