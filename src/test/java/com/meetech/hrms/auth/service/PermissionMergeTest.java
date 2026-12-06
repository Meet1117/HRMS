package com.meetech.hrms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import com.meetech.hrms.auth.repository.RolePermissionRepository.Grant;
import com.meetech.hrms.common.security.DataScope;
import com.meetech.hrms.common.security.UserPermissions;

import org.junit.jupiter.api.Test;

class PermissionMergeTest {

    @Test
    void shouldUseWidestScope_whenTwoRolesGrantTheSamePermission() {
        UserPermissions merged = PermissionService.merge(Set.of("EMPLOYEE", "MANAGER"), List.of(
                new Grant("leave.view", DataScope.SELF),
                new Grant("leave.view", DataScope.TEAM)));

        assertThat(merged.scopeOf("leave.view")).contains(DataScope.TEAM);
    }

    @Test
    void shouldPreferAll_overEveryNarrowerScope() {
        UserPermissions merged = PermissionService.merge(Set.of("MANAGER", "HR"), List.of(
                new Grant("employee.view", DataScope.ALL),
                new Grant("employee.view", DataScope.TEAM)));

        assertThat(merged.scopeOf("employee.view")).contains(DataScope.ALL);
    }

    @Test
    void shouldGrantUnscopedPermissions_withoutAScope() {
        UserPermissions merged = PermissionService.merge(Set.of("EMPLOYEE"), List.of(new Grant("leave.apply", null)));

        assertThat(merged.has("leave.apply")).isTrue();
        assertThat(merged.scopeOf("leave.apply")).isEmpty();
    }

    @Test
    void shouldGrantNothing_whenUserHasNoRoles() {
        UserPermissions merged = PermissionService.merge(Set.of(), List.of());

        assertThat(merged.permissions()).isEmpty();
        assertThat(merged.roles()).isEmpty();
    }
}
