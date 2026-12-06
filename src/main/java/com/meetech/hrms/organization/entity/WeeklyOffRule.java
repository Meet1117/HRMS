package com.meetech.hrms.organization.entity;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.SQLRestriction;

/**
 * "Branch X (optionally only shift Y) is off on DAY, every week or only in weeks N of the month".
 * Week N = the N-th occurrence of that weekday in the month (2nd Saturday = week 2).
 */
@Getter
@Setter
@Entity
@Table(name = "weekly_off_rules")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor
public class WeeklyOffRule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    /** Null = branch-level rule. A shift's own rules replace the branch-level ones for that shift. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    /** Comma list such as "2,4"; null = every week. Use {@link #getWeekNumberList()}. */
    @Column(name = "week_numbers", length = 15)
    private String weekNumbers;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** Empty list = every week. */
    public List<Integer> getWeekNumberList() {
        if (weekNumbers == null || weekNumbers.isBlank()) {
            return List.of();
        }
        return Arrays.stream(weekNumbers.split(",")).map(String::trim).map(Integer::valueOf).toList();
    }

    /** Stores the weeks sorted and de-duplicated; empty or null = every week. */
    public void setWeekNumberList(List<Integer> weeks) {
        this.weekNumbers = weeks == null || weeks.isEmpty() ? null
                : weeks.stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }
}
