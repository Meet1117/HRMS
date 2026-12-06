package com.meetech.hrms.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;

/**
 * A page of the software menu (Dashboard, Attendance, Config → Shifts, …) – seeded by Flyway.
 * Every permission belongs to one page; a Setup role allows or blocks whole pages.
 */
@Getter
@Entity
@Table(name = "app_pages")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppPage extends BaseEntity {

    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Sidebar group the page sits in (Main, My Space, Config, …). */
    @Column(name = "menu_group", nullable = false, length = 40)
    private String menuGroup;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
