package com.meetech.hrms.organization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** A pay/seniority grade. */
@Getter
@Setter
@Entity
@Table(name = "grades")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class Grade extends MasterData {

    /** Ordering of grades (e.g. G1 = 1). */
    @Column(name = "level", nullable = false)
    private int level;
}
