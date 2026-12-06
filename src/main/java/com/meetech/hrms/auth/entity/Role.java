package com.meetech.hrms.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;

/** One of the fixed roles (EMPLOYEE, MANAGER, HR, MANAGEMENT, SUPER_ADMIN) – seeded by Flyway. */
@Getter
@Entity
@Table(name = "roles")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Role extends BaseEntity {

    public static final String EMPLOYEE = "EMPLOYEE";
    public static final String SUPER_ADMIN = "SUPER_ADMIN";

    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** Super Admin always has every permission; its permissions cannot be edited. */
    public boolean hasAllPermissions() {
        return SUPER_ADMIN.equals(code);
    }
}
