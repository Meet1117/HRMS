package com.meetech.hrms.auth.entity;

import java.time.Instant;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import org.hibernate.annotations.SQLRestriction;

/** A login account (table {@code users}). HR data lives on the employee record (Step 4). */
@Getter
@Entity
@Table(name = "users")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@ToString(onlyExplicitlyIncluded = true)
public class User extends BaseEntity {

    @ToString.Include
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    /** "First Last" – what screens show; kept in step by {@link #rename}. */
    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Setter
    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Setter
    @Column(name = "employee_id")
    private Long employeeId;

    /** The account's one Setup role (page ceiling + Setup access). Required – set it before saving. */
    @Setter
    @Column(name = "setup_role_id", nullable = false)
    private Long setupRoleId;

    @Setter
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Setter
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = true;

    @Setter
    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Setter
    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Setter
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    /** @param displayName split into first name (first word) and last name (the rest) */
    public User(String username, String email, String displayName, String passwordHash) {
        this.username = normalize(username);
        this.email = normalize(email);
        this.passwordHash = passwordHash;
        setDisplayName(displayName);
    }

    public User(String username, String email, String firstName, String lastName, String passwordHash) {
        this.username = normalize(username);
        this.email = normalize(email);
        this.passwordHash = passwordHash;
        rename(firstName, lastName);
    }

    /** Sets first + last name and the display name built from them. */
    public void rename(String firstName, String lastName) {
        this.firstName = firstName.trim();
        this.lastName = lastName == null || lastName.isBlank() ? null : lastName.trim();
        this.displayName = this.lastName == null ? this.firstName : this.firstName + " " + this.lastName;
    }

    /** Sets the display name, splitting it into first name (first word) and last name (the rest). */
    public void setDisplayName(String displayName) {
        String trimmed = displayName.trim();
        int space = trimmed.indexOf(' ');
        rename(space < 0 ? trimmed : trimmed.substring(0, space), space < 0 ? null : trimmed.substring(space + 1));
    }

    public void changeUsername(String username) {
        this.username = normalize(username);
    }

    /** Sets a new (already hashed) password. */
    public void changePasswordHash(String newPasswordHash, Instant changedAt) {
        this.passwordHash = newPasswordHash;
        this.passwordChangedAt = changedAt;
    }

    public void changeEmail(String email) {
        this.email = normalize(email);
    }

    /** Usernames and emails are stored lower-case so login is case-insensitive. */
    public static String normalize(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
