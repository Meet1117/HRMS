package com.meetech.hrms.employee.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/**
 * The employee's job from {@code effectiveFrom} on (a full snapshot). Rows are only added, never
 * changed – the history is the record of promotions, transfers and manager changes.
 */
@Getter
@Setter
@Entity
@Table(name = "employee_job_history")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class EmployeeJobHistory extends JobAssignment {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 30)
    private JobChangeType changeType;

    @Column(name = "reason", length = 500)
    private String reason;
}
