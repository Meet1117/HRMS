package com.meetech.hrms.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;
import com.meetech.hrms.common.security.DataScope;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** "Role X has permission Y (with scope Z)". */
@Getter
@Entity
@Table(name = "role_permissions")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RolePermission extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "data_scope", length = 20)
    private DataScope dataScope;

    public RolePermission(Role role, Permission permission, DataScope dataScope) {
        this.role = role;
        this.permission = permission;
        this.dataScope = dataScope;
    }
}
