package com.meetech.hrms.organization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** An office location. Employees, holidays, shifts and weekly offs belong to a branch. */
@Getter
@Setter
@Entity
@Table(name = "branches")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class Branch extends MasterData {

    @Column(name = "address_line1", length = 200)
    private String addressLine1;

    @Column(name = "address_line2", length = 200)
    private String addressLine2;

    @Column(name = "city", length = 100)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 40)
    private IndianState state;

    @Column(name = "pincode", length = 6)
    private String pincode;

    /** Time zone of the branch (all Indian branches: Asia/Kolkata). */
    @Column(name = "timezone", nullable = false, length = 40)
    private String timezone = "Asia/Kolkata";
}
