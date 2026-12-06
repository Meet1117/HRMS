package com.meetech.hrms.common.security;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What a user may do, merged from all their roles.
 *
 * @param roles       role codes, e.g. EMPLOYEE, MANAGER
 * @param permissions every granted permission code
 * @param scopes      data scope of each granted <i>scoped</i> permission (widest across roles)
 */
public record UserPermissions(Set<String> roles, Set<String> permissions, Map<String, DataScope> scopes)
        implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final UserPermissions NONE = new UserPermissions(Set.of(), Set.of(), Map.of());

    public UserPermissions {
        roles = Set.copyOf(roles);
        permissions = Set.copyOf(permissions);
        scopes = Map.copyOf(scopes);
    }

    public boolean has(String permission) {
        return permissions.contains(permission);
    }

    public Optional<DataScope> scopeOf(String permission) {
        return Optional.ofNullable(scopes.get(permission));
    }
}
