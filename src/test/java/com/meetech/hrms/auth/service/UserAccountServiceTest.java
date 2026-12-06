package com.meetech.hrms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.meetech.hrms.auth.entity.Role;
import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.repository.RoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.auth.repository.UserRoleRepository;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.security.UserPermissions;
import com.meetech.hrms.common.security.UserSessionManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** An employee's exit deactivates their account – but never the last one that keeps the system manageable. */
class UserAccountServiceTest {

    private static final long EMPLOYEE_ID = 40L;
    private static final long USER_ID = 4L;

    private final UserRepository userRepository = mock(UserRepository.class);
    private final UserRoleRepository userRoleRepository = mock(UserRoleRepository.class);
    private final PermissionService permissionService = mock(PermissionService.class);
    private final UserSessionManager sessions = mock(UserSessionManager.class);
    private final UserAccountService service = new UserAccountService(userRepository, mock(RoleRepository.class),
            userRoleRepository, permissionService, sessions);

    private User account;

    @BeforeEach
    void setUp() {
        account = new User("meet", "meet@example.com", "Meet Patel", "{bcrypt}x");
        ReflectionTestUtils.setField(account, "id", USER_ID);
        account.setEmployeeId(EMPLOYEE_ID);
        when(userRepository.findByEmployeeId(EMPLOYEE_ID)).thenReturn(Optional.of(account));
        when(userRoleRepository.findRoleCodesByUserId(USER_ID)).thenReturn(List.of(Role.EMPLOYEE));
        when(userRepository.countActiveWithSetupAccess()).thenReturn(3L);
        when(permissionService.load(USER_ID)).thenReturn(new UserPermissions(Set.of(), Set.of(), Map.of()));
    }

    @Test
    void shouldDeactivateTheAccount_andSignItOut_whenTheEmployeeExits() {
        service.deactivateForExit(EMPLOYEE_ID);

        assertThat(account.isActive()).isFalse();
        verify(sessions).expireAllSessions(USER_ID);
    }

    @Test
    void shouldRefuse_whenTheAccountIsTheLastActiveSuperAdmin() {
        when(userRoleRepository.findRoleCodesByUserId(USER_ID)).thenReturn(List.of(Role.EMPLOYEE, Role.SUPER_ADMIN));
        when(userRoleRepository.countActiveUsersWithRole(Role.SUPER_ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.deactivateForExit(EMPLOYEE_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SUPER_ADMIN);
        assertThat(account.isActive()).isTrue();
    }

    @Test
    void shouldRefuse_whenTheAccountIsTheLastOneThatCanOpenSetup() {
        when(userRepository.countActiveWithSetupAccess()).thenReturn(1L);
        when(permissionService.load(USER_ID))
                .thenReturn(new UserPermissions(Set.of(), Set.of(SetupRole.SETUP_ACCESS), Map.of()));

        assertThatThrownBy(() -> service.deactivateForExit(EMPLOYEE_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SETUP_ADMIN);
        verify(sessions, never()).expireAllSessions(USER_ID);
    }
}
