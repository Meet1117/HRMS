package com.meetech.hrms.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;

/** A permission code such as {@code leave.approve}. The catalogue is seeded by Flyway. */
@Getter
@Entity
@Table(name = "permissions")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Permission extends BaseEntity {

    @Column(name = "code", nullable = false, length = 60)
    private String code;

    @Column(name = "module", nullable = false, length = 30)
    private String module;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    /** True if granted together with a data scope (SELF … ALL). */
    @Column(name = "has_scope", nullable = false)
    private boolean hasScope;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** The menu page this permission belongs to – a Setup role allows or blocks whole pages. */
    @Column(name = "page_id")
    private Long pageId;
}
