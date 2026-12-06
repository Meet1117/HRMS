package com.meetech.hrms.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;

import com.meetech.hrms.common.entity.BaseEntity;
import com.meetech.hrms.organization.entity.Branch;
import com.meetech.hrms.organization.entity.Department;
import com.meetech.hrms.organization.entity.Designation;
import com.meetech.hrms.organization.entity.EmploymentType;
import com.meetech.hrms.organization.entity.Grade;
import com.meetech.hrms.organization.entity.Shift;

import lombok.Getter;
import lombok.Setter;

/**
 * The job fields shared by the employee (current job) and each job-history row (the job from a
 * date on). Organization masters are referenced read-only.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class JobAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "designation_id", nullable = false)
    private Designation designation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grade_id")
    private Grade grade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employment_type_id", nullable = false)
    private EmploymentType employmentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporting_manager_id")
    private Employee reportingManager;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private EmployeeStatus status;

    /** Copies every job field from another assignment (history row ↔ employee). */
    public void copyJobFrom(JobAssignment other) {
        this.branch = other.branch;
        this.department = other.department;
        this.designation = other.designation;
        this.grade = other.grade;
        this.shift = other.shift;
        this.employmentType = other.employmentType;
        this.reportingManager = other.reportingManager;
        this.status = other.status;
    }
}
