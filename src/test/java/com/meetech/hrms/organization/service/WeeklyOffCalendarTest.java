package com.meetech.hrms.organization.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import com.meetech.hrms.organization.service.WeeklyOffCalendar.Rule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WeeklyOffCalendarTest {

    private static final Long NIGHT_SHIFT = 7L;
    private static final Rule EVERY_SUNDAY = new Rule(null, DayOfWeek.SUNDAY, List.of());
    private static final Rule SECOND_FOURTH_SATURDAY = new Rule(null, DayOfWeek.SATURDAY, List.of(2, 4));
    private static final Rule NIGHT_EVERY_SATURDAY = new Rule(NIGHT_SHIFT, DayOfWeek.SATURDAY, List.of());

    // April 2026: Saturdays are 4, 11, 18, 25; Sundays 5, 12, 19, 26
    @ParameterizedTest(name = "{0} → week {1}")
    @CsvSource({"2026-04-04, 1", "2026-04-11, 2", "2026-04-18, 3", "2026-04-25, 4", "2026-05-30, 5", "2026-05-31, 5"})
    void shouldCountWeekOfMonth_asOccurrenceOfThatWeekday(LocalDate date, int expectedWeek) {
        assertThat(WeeklyOffCalendar.weekOfMonth(date)).isEqualTo(expectedWeek);
    }

    @Test
    void shouldBeOff_everySunday() {
        List<Rule> rules = List.of(EVERY_SUNDAY);

        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, null, LocalDate.of(2026, 4, 5))).isTrue();
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, null, LocalDate.of(2026, 4, 6))).isFalse();
    }

    @Test
    void shouldBeOff_onlyOnSecondAndFourthSaturday() {
        List<Rule> rules = List.of(EVERY_SUNDAY, SECOND_FOURTH_SATURDAY);

        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, null, LocalDate.of(2026, 4, 4))).isFalse();   // 1st
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, null, LocalDate.of(2026, 4, 11))).isTrue();   // 2nd
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, null, LocalDate.of(2026, 4, 18))).isFalse();  // 3rd
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, null, LocalDate.of(2026, 4, 25))).isTrue();   // 4th
    }

    @Test
    void shouldNotBeOff_onFifthSaturday_whenRuleSaysSecondAndFourth() {
        assertThat(WeeklyOffCalendar.isWeeklyOff(List.of(SECOND_FOURTH_SATURDAY), null, LocalDate.of(2026, 5, 30)))
                .isFalse();
    }

    @Test
    void shouldReplaceBranchRules_whenShiftHasItsOwn() {
        List<Rule> rules = List.of(EVERY_SUNDAY, NIGHT_EVERY_SATURDAY);

        // Night shift: Saturday off, Sunday NOT off (its own rules replace the branch's)
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, NIGHT_SHIFT, LocalDate.of(2026, 4, 4))).isTrue();
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, NIGHT_SHIFT, LocalDate.of(2026, 4, 5))).isFalse();
    }

    @Test
    void shouldUseBranchRules_whenShiftHasNoneOfItsOwn() {
        List<Rule> rules = List.of(EVERY_SUNDAY, NIGHT_EVERY_SATURDAY);
        long dayShift = 3L;

        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, dayShift, LocalDate.of(2026, 4, 5))).isTrue();
        assertThat(WeeklyOffCalendar.isWeeklyOff(rules, dayShift, LocalDate.of(2026, 4, 4))).isFalse();
    }

    @Test
    void shouldNeverBeOff_withoutRules() {
        assertThat(WeeklyOffCalendar.isWeeklyOff(List.of(), null, LocalDate.of(2026, 4, 5))).isFalse();
    }
}
