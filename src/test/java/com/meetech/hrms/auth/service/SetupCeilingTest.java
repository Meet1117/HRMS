package com.meetech.hrms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;

import com.meetech.hrms.auth.service.PermissionService.Ceiling;
import com.meetech.hrms.common.security.DataScope;
import com.meetech.hrms.common.security.UserPermissions;

import org.junit.jupiter.api.Test;

/** The Setup role is the ceiling over the software roles (Setup has higher priority). */
class SetupCeilingTest {

    private static final UserPermissions HR = new UserPermissions(Set.of("EMPLOYEE", "HR"),
            Set.of("dashboard.view", "leave.view", "leave.approve", "shift.view", "shift.manage"),
            Map.of("leave.view", DataScope.ALL, "leave.approve", DataScope.ALL));

    @Test
    void shouldKeepOnlyPermissionsOfAllowedPages_withTheirScopes() {
        UserPermissions result = PermissionService.applyCeiling(HR,
                new Ceiling(false, Set.of("dashboard.view", "leave.view", "leave.approve"), false));

        assertThat(result.permissions()).containsExactlyInAnyOrder("dashboard.view", "leave.view", "leave.approve");
        assertThat(result.scopeOf("leave.approve")).contains(DataScope.ALL);
        assertThat(result.roles()).containsExactlyInAnyOrder("EMPLOYEE", "HR");
    }

    @Test
    void shouldNotAddPermissions_thatNoSoftwareRoleGrants() {
        UserPermissions result = PermissionService.applyCeiling(HR,
                new Ceiling(false, Set.of("dashboard.view", "employee.view", "role.manage"), false));

        assertThat(result.permissions()).containsExactly("dashboard.view");
    }

    @Test
    void shouldKeepEverything_forEveryPage_andAddSetupAccess() {
        UserPermissions result = PermissionService.applyCeiling(HR, new Ceiling(true, Set.of(), true));

        assertThat(result.permissions()).containsAll(HR.permissions()).contains("setup.access");
        assertThat(result.scopes()).isEqualTo(HR.scopes());
    }

    @Test
    void shouldGiveSetupAccess_evenWithoutAnyPage() {
        UserPermissions result = PermissionService.applyCeiling(HR, new Ceiling(false, Set.of(), true));

        assertThat(result.permissions()).containsExactly("setup.access");
    }

    @Test
    void shouldGiveNothing_withoutASetupRole() {
        UserPermissions result = PermissionService.applyCeiling(HR, Ceiling.NOTHING);

        assertThat(result.permissions()).isEmpty();
        assertThat(result.scopes()).isEmpty();
    }
}
