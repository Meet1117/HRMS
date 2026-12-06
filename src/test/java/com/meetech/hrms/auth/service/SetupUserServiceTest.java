package com.meetech.hrms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.meetech.hrms.auth.dto.UserAccountRequest;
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
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.security.UserSessionManager;
import com.meetech.hrms.common.util.EmployeeLookup;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Account rules of Setup → Users that must never break (lock-out protection, own roles). */
class SetupUserServiceTest {

    private static final long ACTOR_ID = 1L;
    private static final long TARGET_ID = 2L;
    private static final long ADMINISTRATOR_ID = 10L;
    private static final long STANDARD_USER_ID = 11L;
    private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");

    private final UserRepository userRepository = mock(UserRepository.class);
    private final UserRoleRepository userRoleRepository = mock(UserRoleRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final SetupRoleRepository setupRoleRepository = mock(SetupRoleRepository.class);
    private final UserSessionManager sessions = mock(UserSessionManager.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final SetupUserService service = new SetupUserService(userRepository, userRoleRepository,
            mock(PasswordResetTokenRepository.class), mock(PasswordHistoryRepository.class), roleRepository,
            setupRoleRepository, mock(PermissionService.class), mock(PasswordService.class),
            mock(PasswordResetService.class), new AccountLockPolicy(clock), sessions, mock(AccessMapper.class),
            mock(EmployeeLookup.class), clock);

    private User target;

    @BeforeEach
    void setUp() {
        target = new User("meet", "meet@example.com", "Meet", "Patel", "{bcrypt}x");
        ReflectionTestUtils.setField(target, "id", TARGET_ID);
        ReflectionTestUtils.setField(target, "version", 3L);
        target.setSetupRoleId(ADMINISTRATOR_ID);
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));
        SetupRole administrator = setupRole(SetupRole.ADMINISTRATOR, true);
        SetupRole standardUser = setupRole(SetupRole.STANDARD_USER, false);
        when(setupRoleRepository.findById(ADMINISTRATOR_ID)).thenReturn(Optional.of(administrator));
        when(setupRoleRepository.findById(STANDARD_USER_ID)).thenReturn(Optional.of(standardUser));
        when(roleRepository.findByCodeIn(anyCollection())).thenAnswer(invocation -> invocation.<Set<String>>getArgument(0)
                .stream().map(SetupUserServiceTest::role).toList());
        currentRoles(Role.EMPLOYEE);
    }

    @Test
    void shouldRefuse_whenUsersChangeTheirOwnRoles() {
        assertThatThrownBy(() -> service.update(TARGET_ID, request(ADMINISTRATOR_ID, "MANAGER"), TARGET_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("own roles");
    }

    @Test
    void shouldRefuse_whenUsersChangeTheirOwnSetupRole() {
        assertThatThrownBy(() -> service.update(TARGET_ID, request(STANDARD_USER_ID), TARGET_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("own roles");
    }

    @Test
    void shouldProtectTheLastActiveAccountWithSetupAccess() {
        when(userRepository.countActiveWithSetupAccess()).thenReturn(1L);

        assertThatThrownBy(() -> service.update(TARGET_ID, request(STANDARD_USER_ID), ACTOR_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SETUP_ADMIN);
        assertThatThrownBy(() -> service.setActive(TARGET_ID, false, ACTOR_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SETUP_ADMIN);
    }

    @Test
    void shouldProtectTheLastActiveSuperAdmin() {
        currentRoles(Role.EMPLOYEE, Role.SUPER_ADMIN);
        when(userRoleRepository.findRoleCodesByUserId(TARGET_ID)).thenReturn(List.of(Role.EMPLOYEE, Role.SUPER_ADMIN));
        when(userRoleRepository.countActiveUsersWithRole(Role.SUPER_ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.update(TARGET_ID, request(ADMINISTRATOR_ID, "MANAGER"), ACTOR_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SUPER_ADMIN);
        assertThatThrownBy(() -> service.setActive(TARGET_ID, false, ACTOR_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SUPER_ADMIN);
    }

    @Test
    void shouldNeverDeleteYourself_orTheLastAccountThatCanOpenSetup() {
        assertThatThrownBy(() -> service.delete(TARGET_ID, TARGET_ID)).hasMessageContaining("your own account");

        when(userRepository.countActiveWithSetupAccess()).thenReturn(1L);
        assertThatThrownBy(() -> service.delete(TARGET_ID, ACTOR_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SETUP_ADMIN);
        verify(userRepository, never()).hardDelete(anyLong());
    }

    @Test
    void shouldRefuseToDeactivateYourself_andNotSignAnyoneOut() {
        assertThatThrownBy(() -> service.setActive(TARGET_ID, false, TARGET_ID))
                .hasMessageContaining("your own account");
        verify(sessions, never()).expireAllSessions(anyLong());
    }

    @Test
    void shouldRefuseAUsernameAnotherAccountHas() {
        when(userRepository.existsByUsernameAndIdNot("meet", TARGET_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.update(TARGET_ID, request(ADMINISTRATOR_ID), ACTOR_ID))
                .hasMessage("Another account already uses this username.");
    }

    @Test
    void shouldWorkOutTheStatus() {
        assertThat(service.statusOf(target)).isEqualTo(UserAccountStatus.INVITED);
        target.setLastLoginAt(NOW.minusSeconds(60));
        assertThat(service.statusOf(target)).isEqualTo(UserAccountStatus.ACTIVE);
        target.setLockedUntil(NOW.plusSeconds(60));
        assertThat(service.statusOf(target)).isEqualTo(UserAccountStatus.LOCKED);
        target.setActive(false);
        assertThat(service.statusOf(target)).isEqualTo(UserAccountStatus.INACTIVE);
    }

    // ------------------------------------------------------------------ helpers

    private void currentRoles(String... codes) {
        List<UserRole> roles = Arrays.stream(codes).map(code -> new UserRole(target, role(code))).toList();
        when(userRoleRepository.findByUserIdWithRole(TARGET_ID)).thenReturn(roles);
    }

    /** Same details as the target; only the roles differ. */
    private static UserAccountRequest request(long setupRoleId, String... roles) {
        return new UserAccountRequest("Meet", "Patel", "meet@example.com", "meet", null, setupRoleId,
                Set.of(roles), 3L);
    }

    private static Role role(String code) {
        Role role = mock(Role.class);
        when(role.getCode()).thenReturn(code);
        return role;
    }

    private static SetupRole setupRole(String code, boolean setupAccess) {
        SetupRole setupRole = mock(SetupRole.class);
        when(setupRole.getCode()).thenReturn(code);
        when(setupRole.getId()).thenReturn(SetupRole.ADMINISTRATOR.equals(code) ? ADMINISTRATOR_ID : STANDARD_USER_ID);
        when(setupRole.grantsSetupAccess()).thenReturn(setupAccess);
        return setupRole;
    }
}
