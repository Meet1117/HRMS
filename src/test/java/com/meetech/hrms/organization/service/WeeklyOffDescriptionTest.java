package com.meetech.hrms.organization.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.util.List;

import com.meetech.hrms.organization.entity.WeeklyOffRule;

import org.junit.jupiter.api.Test;

class WeeklyOffDescriptionTest {

    @Test
    void shouldDescribeRulesInPlainWords() {
        assertThat(WeeklyOffRuleService.describe(rule(DayOfWeek.SUNDAY, List.of()))).isEqualTo("Every Sunday");
        assertThat(WeeklyOffRuleService.describe(rule(DayOfWeek.SATURDAY, List.of(4, 2)))).isEqualTo("2nd & 4th Saturday");
        assertThat(WeeklyOffRuleService.describe(rule(DayOfWeek.SATURDAY, List.of(1, 3, 5))))
                .isEqualTo("1st, 3rd & 5th Saturday");
        assertThat(WeeklyOffRuleService.describe(rule(DayOfWeek.FRIDAY, List.of(1)))).isEqualTo("1st Friday");
    }

    private static WeeklyOffRule rule(DayOfWeek day, List<Integer> weeks) {
        WeeklyOffRule rule = new WeeklyOffRule();
        rule.setDayOfWeek(day);
        rule.setWeekNumberList(weeks);
        return rule;
    }
}
