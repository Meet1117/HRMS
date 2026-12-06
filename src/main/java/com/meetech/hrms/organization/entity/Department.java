package com.meetech.hrms.organization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/** A department; may sit under a parent department. */
@Getter
@Setter
@Entity
@Table(name = "departments")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class Department extends MasterData {

    /** Parent department (sub-departments); null = top level. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_department_id")
    private Department parent;

    /** TODO(employee): link to the employee record when employees exist - Step 4 */
    @Column(name = "head_employee_id")
    private Long headEmployeeId;
}
