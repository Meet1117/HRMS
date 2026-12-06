package com.meetech.hrms.auth.service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.meetech.hrms.auth.dto.AccountOptionResponse;
import com.meetech.hrms.auth.dto.AssignedUserInfo;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.entity.UserRole;
import com.meetech.hrms.auth.repository.RoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository;
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.common.security.UserSessionManager;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * User accounts as other modules see them: the account assigned to an employee ("Assign User" on the
 * employee record), and the initial roles of new accounts. Accounts themselves are created and managed
 * only in Setup → Users ({@link SetupUserService}).
 *
 * <p>An account is assigned to at most one employee and an employee has at most one account. The
 * assignment decides whose data "Own" and "Team" scopes mean, so accounts whose assignment changes are
 * signed out and pick up the new one when they sign in again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAccountService {

    static final String ASSIGNED_USERNAME = "assignedUsername";

    private static final int RANDOM_SECRET_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PermissionService permissionService;
    private final UserSessionManager userSessionManager;

    /** The account assigned to the employee, if any, with its software role names. */
    public Optional<AssignedUserInfo> assignedUserOf(Long employeeId) {
        return userRepository.findByEmployeeId(employeeId).map(user -> {
            List<String> codes = userRoleRepository.findRoleCodesByUserId(user.getId());
            Map<String, String> names = roleRepository.findByCodeIn(codes).stream()
                    .collect(Collectors.toMap(Role::getCode, Role::getName));
            return new AssignedUserInfo(user.getId(), user.getUsername(), user.getDisplayName(), user.isActive(),
                    codes.stream().map(code -> names.getOrDefault(code, code)).toList());
        });
    }

    /** Fewest characters before searching – shorter text matches too much to be useful. */
    public static final int SEARCH_MIN_LENGTH = 3;
    public static final int SEARCH_MAX_RESULTS = 10;

    /**
     * Accounts an employee can be given, best matches first (see {@link UserRepository#searchAssignable}).
     *
     * @param text       at least {@value #SEARCH_MIN_LENGTH} characters of a username, name or email
     * @param employeeId when editing an employee: their own account is offered too (may be null)
     * @param limit      at most {@value #SEARCH_MAX_RESULTS}
     */
    public List<AccountOptionResponse> searchAssignable(String text, Long employeeId, int limit) {
        String exact = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (exact.length() < SEARCH_MIN_LENGTH) {
            throw new ValidationException("Type at least " + SEARCH_MIN_LENGTH + " characters.",
                    Map.of("q", "Type at least " + SEARCH_MIN_LENGTH + " characters."));
        }
        String escaped = escapeLike(exact);
        int size = Math.max(1, Math.min(limit, SEARCH_MAX_RESULTS));
        return userRepository.searchAssignable(exact, escaped + "%", "% " + escaped + "%", "%" + escaped + "%",
                        employeeId, PageRequest.of(0, size)).stream()
                .map(user -> new AccountOptionResponse(user.getId(), user.getUsername(), user.getDisplayName(),
                        user.getEmail(), user.isActive()))
                .toList();
    }

    /** Typed text is data, not a pattern: \, % and _ match themselves. */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** employee id → username of its assigned account (Excel export). */
    public Map<Long, String> usernamesByEmployee(Collection<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findByEmployeeIdIn(employeeIds).stream()
                .collect(Collectors.toMap(User::getEmployeeId, User::getUsername));
    }

    /**
     * Why this username can't be assigned to a new employee (Excel import check), or null if it can.
     */
    public String assignProblem(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        Optional<User> user = userRepository.findByUsername(User.normalize(username));
        if (user.isEmpty()) {
            return "No account has this username. Create it in Setup → Users first.";
        }
        // (not Optional.map: a null "no problem" would turn into the "no account" message)
        return user.get().getEmployeeId() == null ? null : "This account is already assigned to another employee.";
    }

    /** employee id → whether its assigned account is active (employees without an account are left out). */
    public Map<Long, Boolean> accountActiveByEmployee(Collection<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findByEmployeeIdIn(employeeIds).stream()
                .collect(Collectors.toMap(User::getEmployeeId, User::isActive));
    }

    /**
     * An exited employee re-joins: their account (if any) can sign in again. Only an account that was
     * switched off is touched.
     */
    @Transactional
    public void reactivateForRejoin(Long employeeId) {
        userRepository.findByEmployeeId(employeeId).filter(user -> !user.isActive()).ifPresent(user -> {
            user.setActive(true);
            userRepository.saveAndFlush(user);
            log.info("Account activated because the employee re-joined: userId={}, employeeId={}",
                    user.getId(), employeeId);
        });
    }

    /**
     * Assigns the account with this username to the employee – replacing any account assigned before –
     * or, with a blank username, leaves the employee without an account.
     *
     * @throws ValidationException (field {@code assignedUsername}) for an unknown username or an account
     *                             already assigned to another employee
     */
    @Transactional
    public void assignToEmployee(Long employeeId, String username) {
        Optional<User> current = userRepository.findByEmployeeId(employeeId);
        String wanted = username == null || username.isBlank() ? null : User.normalize(username);
        if (wanted == null) {
            current.ifPresent(user -> unassign(user, employeeId));
            return;
        }
        User user = userRepository.findByUsername(wanted).orElseThrow(() -> invalid(
                "No account has this username. Create it in Setup → Users first."));
        if (current.isPresent() && current.get().getId().equals(user.getId())) {
            return;                                                  // unchanged
        }
        if (user.getEmployeeId() != null) {
            throw invalid("This account is already assigned to another employee.");
        }
        current.ifPresent(previous -> unassign(previous, employeeId));   // frees the one-account-per-employee index
        user.setEmployeeId(employeeId);
        userRepository.saveAndFlush(user);
        userSessionManager.expireAllSessions(user.getId());
        log.info("Account assigned to employee: userId={}, employeeId={}", user.getId(), employeeId);
    }

    /**
     * An employee who exits can't sign in any more: their account is deactivated and signed out. It is
     * never re-activated automatically – that is done in Setup → Users.
     */
    @Transactional
    public void deactivateForExit(Long employeeId) {
        userRepository.findByEmployeeId(employeeId).filter(User::isActive).ifPresent(user -> {
            if (userRoleRepository.findRoleCodesByUserId(user.getId()).contains(Role.SUPER_ADMIN)
                    && userRoleRepository.countActiveUsersWithRole(Role.SUPER_ADMIN) <= 1) {
                throw new BusinessException(ErrorCode.LAST_SUPER_ADMIN, "This employee's account is the last "
                        + "active Super Admin. Make another account Super Admin first.");
            }
            if (userRepository.countActiveWithSetupAccess() <= 1 && hasSetupAccess(user)) {
                throw new BusinessException(ErrorCode.LAST_SETUP_ADMIN, "This employee's account is the last one "
                        + "that can open Setup. Give Setup access to another account first.");
            }
            user.setActive(false);
            userRepository.saveAndFlush(user);
            userSessionManager.expireAllSessions(user.getId());
            log.info("Account deactivated because the employee exited: userId={}, employeeId={}",
                    user.getId(), employeeId);
        });
    }

    /** Roles for a brand-new account: EMPLOYEE plus any extra (e.g. SUPER_ADMIN for the first admin). */
    @Transactional
    public void grantInitialRoles(User user, String... extraRoleCodes) {
        Set<String> codes = new HashSet<>(List.of(extraRoleCodes));
        codes.add(Role.EMPLOYEE);
        roleRepository.findByCodeIn(codes).forEach(role -> userRoleRepository.save(new UserRole(user, role)));
        permissionService.evictAllAfterCommit();
    }

    /** A long random secret – hashed as the password nobody knows until they set their own. */
    static String randomSecret() {
        byte[] bytes = new byte[RANDOM_SECRET_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private boolean hasSetupAccess(User user) {
        return permissionService.load(user.getId()).has(SetupRole.SETUP_ACCESS);
    }

    private void unassign(User user, Long employeeId) {
        user.setEmployeeId(null);
        userRepository.saveAndFlush(user);
        userSessionManager.expireAllSessions(user.getId());
        log.info("Account unassigned from employee: userId={}, employeeId={}", user.getId(), employeeId);
    }

    private static ValidationException invalid(String message) {
        return new ValidationException(message, Map.of(ASSIGNED_USERNAME, message));
    }
}
