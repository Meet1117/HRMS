package com.meetech.hrms.auth.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;

/** A page a Setup role allows (one row per role + page). */
@Getter
@Entity
@Table(name = "setup_role_pages")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SetupRolePage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setup_role_id", nullable = false)
    private SetupRole setupRole;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "page_id", nullable = false)
    private AppPage page;

    public SetupRolePage(SetupRole setupRole, AppPage page) {
        this.setupRole = setupRole;
        this.page = page;
    }
}
