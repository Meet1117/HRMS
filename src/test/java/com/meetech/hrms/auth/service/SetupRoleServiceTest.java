package com.meetech.hrms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import jakarta.persistence.EntityManager;

import com.meetech.hrms.auth.entity.SetupRole;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.mapper.AccessMapper;
import com.meetech.hrms.auth.repository.AppPageRepository;
import com.meetech.hrms.auth.repository.SetupRolePageRepository;
import com.meetech.hrms.auth.repository.SetupRoleRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.common.exception.ErrorCode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Setup role rules that must never break (lock-out protection) and code generation. */
class SetupRoleServiceTest {

    private static final long ROLE_ID = 7L;
    private static final long ACTOR_ID = 1L;

    private final UserRepository userRepository = mock(UserRepository.class);
    private final SetupRoleService service = new SetupRoleService(mock(SetupRoleRepository.class),
            mock(SetupRolePageRepository.class), mock(AppPageRepository.class), userRepository,
            mock(PermissionService.class), mock(AccessMapper.class), mock(EntityManager.class));

    private SetupRole developers;

    @BeforeEach
    void setUp() {
        developers = new SetupRole("DEVELOPERS", "Developers", null, true);
        ReflectionTestUtils.setField(developers, "id", ROLE_ID);
        User actor = new User("actor", "actor@example.com", "Actor", "{bcrypt}x");
        actor.setSetupRoleId(99L);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(actor));
    }

    @Test
    void shouldRefuseToRemoveSetupAccess_whenNoOtherActiveAccountWouldKeepIt() {
        when(userRepository.countActiveWithSetupAccessOutside(ROLE_ID)).thenReturn(0L);

        assertThatThrownBy(() -> service.checkCanRemoveSetupAccess(developers, ACTOR_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.LAST_SETUP_ADMIN);
    }

    @Test
    void shouldAllowRemovingSetupAccess_whenAnotherActiveAccountKeepsIt() {
        when(userRepository.countActiveWithSetupAccessOutside(ROLE_ID)).thenReturn(1L);

        assertThatCode(() -> service.checkCanRemoveSetupAccess(developers, ACTOR_ID)).doesNotThrowAnyException();
    }

    @Test
    void shouldRefuseToRemoveSetupAccess_fromTheActorsOwnRole() {
        User actor = new User("dev", "dev@example.com", "Dev", "{bcrypt}x");
        actor.setSetupRoleId(ROLE_ID);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(actor));
        when(userRepository.countActiveWithSetupAccessOutside(ROLE_ID)).thenReturn(5L);

        assertThatThrownBy(() -> service.checkCanRemoveSetupAccess(developers, ACTOR_ID))
                .extracting("errorCode").isEqualTo(ErrorCode.ROLE_CHANGE_NOT_ALLOWED);
    }

    @Test
    void shouldMakeAnInternalCodeFromTheName() {
        assertThat(SetupRoleService.codeFrom("Payroll Team")).isEqualTo("PAYROLL_TEAM");
        assertThat(SetupRoleService.codeFrom("  HR & Admin (Pune) ")).isEqualTo("HR_ADMIN_PUNE");
        assertThat(SetupRoleService.codeFrom("€€€")).isEqualTo("ROLE");
        assertThat(SetupRoleService.codeFrom("x".repeat(80))).hasSize(36);
    }
}
