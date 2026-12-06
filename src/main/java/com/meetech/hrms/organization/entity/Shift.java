package com.meetech.hrms.organization.entity;

import java.time.LocalTime;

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

/**
 * A work shift (Day, Night…). Night-shift maths lives in ShiftTimeResolver only.
 */
@Getter
@Setter
@Entity
@Table(name = "shifts")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class Shift extends MasterData {

    /** Null = the shift can be used in every branch. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /** Derived from the times (end before start) – set by the service, never by the user. */
    @Column(name = "crosses_midnight", nullable = false)
    private boolean crossesMidnight;

    @Column(name = "grace_minutes", nullable = false)
    private int graceMinutes;

    /** Minimum worked minutes for a full day. */
    @Column(name = "full_day_minutes", nullable = false)
    private int fullDayMinutes;

    /** Minimum worked minutes for a half day. */
    @Column(name = "half_day_minutes", nullable = false)
    private int halfDayMinutes;
}
