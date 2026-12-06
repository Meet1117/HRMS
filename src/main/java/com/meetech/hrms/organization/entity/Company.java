package com.meetech.hrms.organization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** The company profile – exactly one row (the app is not multi-tenant). */
@Getter
@Setter
@Entity
@Table(name = "company")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class Company extends BaseEntity {

    /** Always TRUE; a unique constraint on it keeps the table to one row. */
    @Column(name = "singleton", nullable = false, updatable = false)
    private boolean singleton = true;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Column(name = "address_line1", length = 200)
    private String addressLine1;

    @Column(name = "address_line2", length = 200)
    private String addressLine2;

    @Column(name = "city", length = 100)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", length = 40)
    private IndianState state;

    @Column(name = "pincode", length = 6)
    private String pincode;

    @Column(name = "pan", length = 10)
    private String pan;

    @Column(name = "tan", length = 10)
    private String tan;

    @Column(name = "gstin", length = 15)
    private String gstin;

    /** EPFO establishment code. */
    @Column(name = "pf_code", length = 30)
    private String pfCode;

    /** ESIC employer code. */
    @Column(name = "esi_code", length = 30)
    private String esiCode;
}
