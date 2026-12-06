package com.meetech.hrms.common.security;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

import org.springframework.security.core.AuthenticatedPrincipal;

/**
 * The logged-in user, stored in the session's SecurityContext. Controllers receive it with
 * {@code @AuthenticationPrincipal CurrentUser user} – never take the user id from the request.
 *
 * <p>Equality is by {@code id} only, so the session registry finds all sessions of a user even
 * after a flag such as {@code mustChangePassword} changes.
 */
public final class CurrentUser implements AuthenticatedPrincipal, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String username;
    private final String displayName;
    private final Long employeeId;
    private final boolean mustChangePassword;

    /**
     * @param employeeId the linked employee record (null until employees exist / for system accounts)
     */
    public CurrentUser(Long id, String username, String displayName, Long employeeId, boolean mustChangePassword) {
        this.id = Objects.requireNonNull(id, "id");
        this.username = username;
        this.displayName = displayName;
        this.employeeId = employeeId;
        this.mustChangePassword = mustChangePassword;
    }

    /** A lookup key for the session registry (only the id matters). */
    public static CurrentUser key(Long id) {
        return new CurrentUser(id, null, null, null, false);
    }

    public Long id() {
        return id;
    }

    public String username() {
        return username;
    }

    public String displayName() {
        return displayName;
    }

    public Long employeeId() {
        return employeeId;
    }

    public boolean mustChangePassword() {
        return mustChangePassword;
    }

    public CurrentUser withPasswordChanged() {
        return new CurrentUser(id, username, displayName, employeeId, false);
    }

    @Override
    public String getName() {
        return username;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CurrentUser that && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "CurrentUser[id=" + id + "]";
    }
}
