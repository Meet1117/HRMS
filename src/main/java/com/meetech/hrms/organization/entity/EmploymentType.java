package com.meetech.hrms.organization.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** Permanent, Probation, Contract, Intern… */
@Getter
@Setter
@Entity
@Table(name = "employment_types")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class EmploymentType extends MasterData {
}
