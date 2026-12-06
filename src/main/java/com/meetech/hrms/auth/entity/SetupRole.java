package com.meetech.hrms.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/**
 * The Setup role of a user account (exactly one per account): which pages of the software the account
 * may reach at all (the ceiling over its software roles) and whether it may open Setup.
 * Administrator always allows every page and Setup.
 */
@Getter
@Entity
@Table(name = "setup_roles")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SetupRole extends BaseEntity {

    public static final String ADMINISTRATOR = "ADMINISTRATOR";
    public static final String STANDARD_USER = "STANDARD_USER";

    /** Authority added to the user's permissions when the Setup role grants Setup. */
    public static final String SETUP_ACCESS = "setup.access";

    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Column(name = "description", length = 255)
    private String description;

    @Setter
    @Column(name = "setup_access", nullable = false)
    private boolean setupAccess;

    /** Built-in (Administrator, Standard User): cannot be deleted. */
    @Column(name = "is_system", nullable = false)
    private boolean system;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** Sort order of roles created in Setup → Roles (after the built-in ones). */
    public static final int CUSTOM_SORT_ORDER = 100;

    /** A custom Setup role (Setup → Roles). */
    public SetupRole(String code, String name, String description, boolean setupAccess) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.setupAccess = setupAccess;
        this.sortOrder = CUSTOM_SORT_ORDER;
    }

    /** Administrator: every page, including pages added later; cannot be edited. */
    public boolean allowsEveryPage() {
        return ADMINISTRATOR.equals(code);
    }

    public boolean grantsSetupAccess() {
        return allowsEveryPage() || setupAccess;
    }
}
