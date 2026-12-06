package com.meetech.hrms.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.meetech.hrms.common.exception.ResourceNotFoundException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class DataScopeServiceTest {

    private static final long MY_EMPLOYEE_ID = 10L;
    private static final long OTHER_EMPLOYEE_ID = 20L;

    private final UserPermissionsProvider provider = mock(UserPermissionsProvider.class);
    private final EmployeeScopeResolver resolver = mock(EmployeeScopeResolver.class);
    private final DataScopeService dataScope = new DataScopeService(provider, resolver);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAllowAnyRecord_withAllScope() {
        signedInWith(Map.of("leave.view", DataScope.ALL));

        assertThat(dataScope.canAccess("leave.view", OTHER_EMPLOYEE_ID)).isTrue();
    }

    @Test
    void shouldAllowOwnRecord_withSelfScope() {
        signedInWith(Map.of("leave.view", DataScope.SELF));

        assertThat(dataScope.canAccess("leave.view", MY_EMPLOYEE_ID)).isTrue();
    }

    @Test
    void shouldThrow404_whenSelfScopedUserOpensSomeoneElsesRecord() {
        signedInWith(Map.of("leave.view", DataScope.SELF));

        assertThatThrownBy(() -> dataScope.checkAccess("leave.view", OTHER_EMPLOYEE_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldAskTheResolver_forTeamScope() {
        signedInWith(Map.of("leave.view", DataScope.TEAM));
        when(resolver.isInScope(eq(DataScope.TEAM), eq(MY_EMPLOYEE_ID), eq(OTHER_EMPLOYEE_ID))).thenReturn(true);

        assertThat(dataScope.canAccess("leave.view", OTHER_EMPLOYEE_ID)).isTrue();
    }

    @Test
    void shouldDeny_whenPermissionIsNotHeld() {
        signedInWith(Map.of());

        assertThat(dataScope.canAccess("leave.view", MY_EMPLOYEE_ID)).isFalse();
        assertThatThrownBy(() -> dataScope.scopeFor("leave.view")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldDenyOwnScopes_whenUserHasNoEmployeeRecord() {
        signedInWith(Map.of("leave.view", DataScope.TEAM), null);

        assertThat(dataScope.canAccess("leave.view", OTHER_EMPLOYEE_ID)).isFalse();
    }

    @Test
    void shouldDeny_whenResolverSaysOutOfScope() {
        signedInWith(Map.of("leave.view", DataScope.DEPARTMENT));

        assertThat(dataScope.canAccess("leave.view", OTHER_EMPLOYEE_ID)).isFalse();
        assertThat(dataScope.canAccess("leave.view", MY_EMPLOYEE_ID)).isTrue();
    }

    private void signedInWith(Map<String, DataScope> scopes) {
        signedInWith(scopes, MY_EMPLOYEE_ID);
    }

    private void signedInWith(Map<String, DataScope> scopes, Long employeeId) {
        CurrentUser user = new CurrentUser(1L, "u", "U", employeeId, false);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
        when(provider.load(any())).thenReturn(new UserPermissions(Set.of("EMPLOYEE"), scopes.keySet(), scopes));
    }
}
