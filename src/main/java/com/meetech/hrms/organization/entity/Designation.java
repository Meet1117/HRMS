package com.meetech.hrms.organization.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** A job title, e.g. Software Engineer. */
@Getter
@Setter
@Entity
@Table(name = "designations")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class Designation extends MasterData {
}
