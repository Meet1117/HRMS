package com.meetech.hrms.common.security;

import java.util.Objects;

import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Data-scope checks for services (CLAUDE.md: "data scope checked in service; out-of-scope → 404").
 *
 * <pre>
 *   DataScope scope = dataScope.scopeFor("leave.view");          // build the list query from it
 *   dataScope.checkAccess("leave.view", request.getEmployeeId()); // one record: 404 if out of scope
 * </pre>
 * The endpoint's {@code @PreAuthorize} has already checked that the user holds the permission at all.
 */
@Service
@RequiredArgsConstructor
public class DataScopeService {

    private final UserPermissionsProvider permissionsProvider;
    private final EmployeeScopeResolver employeeScopeResolver;

    /** The current user's scope for a scoped permission. Throws 403 if they don't hold it. */
    public DataScope scopeFor(String permission) {
        CurrentUser user = currentUser();
        return permissionsProvider.load(user.id()).scopeOf(permission)
                .orElseThrow(() -> new AccessDeniedException("Missing scoped permission " + permission));
    }

    /** True if the current user may see/act on a record owned by {@code ownerEmployeeId}. */
    public boolean canAccess(String permission, Long ownerEmployeeId) {
        CurrentUser user = currentUser();
        DataScope scope = permissionsProvider.load(user.id()).scopeOf(permission).orElse(null);
        if (scope == null) {
            return false;
        }
        if (scope == DataScope.ALL) {
            return true;
        }
        if (user.employeeId() == null || ownerEmployeeId == null) {
            return false;
        }
        if (Objects.equals(user.employeeId(), ownerEmployeeId)) {
            return true;                                   // every scope includes the user's own records
        }
        return scope != DataScope.SELF
                && employeeScopeResolver.isInScope(scope, user.employeeId(), ownerEmployeeId);
    }

    /** Throws 404 (never 403 – we don't reveal that the record exists) when out of scope. */
    public void checkAccess(String permission, Long ownerEmployeeId) {
        if (!canAccess(permission, ownerEmployeeId)) {
            throw new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND, null);
        }
    }

    private static CurrentUser currentUser() {
        return SecurityUtils.currentUser()
                .orElseThrow(() -> new AccessDeniedException("No signed-in user"));
    }
}
