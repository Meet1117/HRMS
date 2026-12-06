package com.meetech.hrms.auth.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.meetech.hrms.auth.dto.ChangePasswordRequest;
import com.meetech.hrms.auth.dto.CurrentUserResponse;
import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SignInOutcome;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.mapper.UserMapper;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository;
import com.meetech.hrms.common.config.HrmsProperties;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.UnauthorizedException;
import com.meetech.hrms.common.exception.ValidationException;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.security.UserPermissions;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifies credentials and manages the logged-in user's own password. Starting/ending the HTTP
 * session is the web layer's job ({@code SessionLoginHandler}); this class knows nothing about HTTP.
 */
@Slf4j
@Service
public class AuthService {

    private final SignInLogService signInLogService;
    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final AccountLockPolicy accountLockPolicy;
    private final UserMapper userMapper;
    private final PermissionService permissionService;
    private final UserRoleRepository userRoleRepository;
    private final HrmsProperties properties;
    private final Clock clock;

    /** Compared against when the user is unknown, so response time doesn't reveal which accounts exist. */
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordService passwordService,
                       AccountLockPolicy accountLockPolicy, UserMapper userMapper,
                       PermissionService permissionService, UserRoleRepository userRoleRepository, Clock clock,
                       SignInLogService signInLogService, HrmsProperties properties) {
        this.signInLogService = signInLogService;
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.accountLockPolicy = accountLockPolicy;
        this.userMapper = userMapper;
        this.permissionService = permissionService;
        this.userRoleRepository = userRoleRepository;
        this.clock = clock;
        this.dummyHash = passwordService.hash("timing-equaliser-" + System.nanoTime());
    }

    /**
     * Checks username + password. An email is not accepted – several accounts may share one – with a
     * single exception: the first admin's email (HRMS_ADMIN_EMAIL) also signs in the built-in Super
     * Admin (see {@link #findAccount}). Wrong passwords are counted (and committed, even though this
     * throws) so the account locks after {@value AccountLockPolicy#MAX_FAILED_ATTEMPTS} tries.
     *
     * Every attempt – successful or not – is written to the sign-in log (Setup → User Logs).
     *
     * @param userAgent the browser's User-Agent header (may be null)
     * @throws UnauthorizedException INVALID_CREDENTIALS (always the same generic message) or
     *                               ACCOUNT_LOCKED
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public CurrentUser authenticate(String identifier, String rawPassword, String clientIp, String userAgent) {
        User user = findAccount(identifier);
        if (user == null || !user.isActive()) {
            passwordService.matches(rawPassword, dummyHash);
            SignInOutcome outcome = user == null ? SignInOutcome.UNKNOWN_ACCOUNT : SignInOutcome.INACTIVE;
            signInLogService.record(user, identifier, outcome, clientIp, userAgent);
            log.info("Login failed: unknown or inactive account, ip={}", clientIp);
            throw invalidCredentials();
        }
        if (accountLockPolicy.isLocked(user)) {
            signInLogService.record(user, identifier, SignInOutcome.LOCKED, clientIp, userAgent);
            log.info("Login refused, account locked: userId={}, ip={}", user.getId(), clientIp);
            throw accountLocked(user);
        }
        if (!passwordService.matches(rawPassword, user.getPasswordHash())) {
            signInLogService.record(user, identifier, SignInOutcome.WRONG_PASSWORD, clientIp, userAgent);
            boolean lockedNow = accountLockPolicy.recordFailure(user);
            if (lockedNow) {
                log.warn("Account locked after {} failed attempts: userId={}, ip={}",
                        AccountLockPolicy.MAX_FAILED_ATTEMPTS, user.getId(), clientIp);
                throw accountLocked(user);
            }
            log.info("Login failed: wrong password, userId={}, attempt={}, ip={}",
                    user.getId(), user.getFailedAttempts(), clientIp);
            throw invalidCredentials();
        }

        accountLockPolicy.unlock(user);
        user.setLastLoginAt(Instant.now(clock));
        signInLogService.record(user, identifier, SignInOutcome.SUCCESS, clientIp, userAgent);
        log.info("Login succeeded: userId={}, ip={}", user.getId(), clientIp);
        return toCurrentUser(user);
    }

    /**
     * The account for a sign-in name: the one with that username. The only other name accepted is the
     * first admin's email (HRMS_ADMIN_EMAIL, agreed 06-Dec-2026) – it means the built-in account
     * (username {@value AdminBootstrap#ADMIN_USERNAME}), and only while that account still has this
     * email and is a Super Admin. Any other account sharing the email still signs in by username only.
     */
    private User findAccount(String identifier) {
        String name = User.normalize(identifier);
        User byUsername = userRepository.findByUsername(name).orElse(null);
        if (byUsername != null) {
            return byUsername;
        }
        String adminEmail = properties.bootstrap().adminEmail();
        if (adminEmail == null || adminEmail.isBlank() || !name.equals(User.normalize(adminEmail))) {
            return null;
        }
        return userRepository.findByUsername(AdminBootstrap.ADMIN_USERNAME)
                .filter(admin -> name.equals(User.normalize(admin.getEmail())))
                .filter(admin -> userRoleRepository.findRoleCodesByUserId(admin.getId()).contains(Role.SUPER_ADMIN))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(Long userId) {
        User user = findActiveUser(userId);
        UserPermissions permissions = permissionService.load(userId);
        Map<String, String> permissionScopes = new TreeMap<>();   // sorted; null value = no scope
        permissions.permissions().forEach(code -> permissionScopes.put(code,
                permissions.scopeOf(code).map(Enum::name).orElse(null)));
        List<String> roles = userRoleRepository.findRoleCodesByUserId(userId);
        return userMapper.toCurrentUserResponse(user, roles, permissionScopes);
    }

    /**
     * Changes the logged-in user's password after checking the current one.
     *
     * @return the updated principal (no longer forced to change password)
     */
    @Transactional
    public CurrentUser changePassword(Long userId, ChangePasswordRequest request) {
        User user = findActiveUser(userId);
        if (!passwordService.matches(request.currentPassword(), user.getPasswordHash())) {
            String message = "Current password is incorrect.";
            throw new ValidationException(message, Map.of("currentPassword", message));
        }
        passwordService.setNewPassword(user, request.newPassword(), "newPassword");
        log.info("Password changed: userId={}", userId);
        return toCurrentUser(user);
    }

    private User findActiveUser(Long userId) {
        return userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.SESSION_EXPIRED, null));
    }

    private static CurrentUser toCurrentUser(User user) {
        return new CurrentUser(user.getId(), user.getUsername(), user.getDisplayName(), user.getEmployeeId(),
                user.isMustChangePassword());
    }

    private static UnauthorizedException invalidCredentials() {
        return new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, null);
    }

    private UnauthorizedException accountLocked(User user) {
        long minutes = accountLockPolicy.minutesRemaining(user);
        String message = "Too many failed attempts. Try again in " + minutes
                + (minutes == 1 ? " minute" : " minutes") + " or reset your password.";
        return new UnauthorizedException(ErrorCode.ACCOUNT_LOCKED, message);
    }
}
