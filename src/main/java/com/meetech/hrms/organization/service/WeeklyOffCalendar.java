package com.meetech.hrms.organization.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Decides whether a date is a weekly off.
 *
 * <ul>
 *   <li>A rule = weekday + weeks of the month (empty = every week). "Week N" is the N-th occurrence
 *       of that weekday in the month, so "2nd & 4th Saturday" = SATURDAY + [2, 4].</li>
 *   <li>If the employee's shift has its own active rules, ONLY those apply (they replace the
 *       branch-level rules). Otherwise the branch-level rules (shift = null) apply.</li>
 *   <li>For a night shift, the date is the shift's start date – the same date its attendance uses.</li>
 * </ul>
 */
public final class WeeklyOffCalendar {

    private static final int DAYS_PER_WEEK = 7;

    private WeeklyOffCalendar() {
    }

    /**
     * @param shiftId null for an employee without a shift-specific rule set
     * @param weeks   empty = every week
     */
    public record Rule(Long shiftId, DayOfWeek dayOfWeek, List<Integer> weeks) {

        public Rule {
            weeks = weeks == null ? List.of() : List.copyOf(weeks);
        }

        boolean matches(LocalDate date) {
            return date.getDayOfWeek() == dayOfWeek && (weeks.isEmpty() || weeks.contains(weekOfMonth(date)));
        }
    }

    /**
     * @param branchRules the branch's ACTIVE rules (branch-level and shift-specific)
     * @param shiftId     the employee's shift (may be null)
     * @param date        the attendance date
     */
    public static boolean isWeeklyOff(Collection<Rule> branchRules, Long shiftId, LocalDate date) {
        List<Rule> shiftRules = shiftId == null ? List.of()
                : branchRules.stream().filter(rule -> Objects.equals(rule.shiftId(), shiftId)).toList();
        List<Rule> applicable = !shiftRules.isEmpty() ? shiftRules
                : branchRules.stream().filter(rule -> rule.shiftId() == null).toList();
        return applicable.stream().anyMatch(rule -> rule.matches(date));
    }

    /** 1 for the first occurrence of that weekday in the month … 5 for the fifth. */
    public static int weekOfMonth(LocalDate date) {
        return (date.getDayOfMonth() - 1) / DAYS_PER_WEEK + 1;
    }
}
