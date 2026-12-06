package com.meetech.hrms.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.Test;

class ShiftTimeResolverTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final LocalTime NINE_THIRTY = LocalTime.of(9, 30);
    private static final LocalTime SIX_THIRTY_PM = LocalTime.of(18, 30);
    private static final LocalTime NINE_PM = LocalTime.of(21, 0);
    private static final LocalTime SIX_AM = LocalTime.of(6, 0);

    @Test
    void shouldNotCrossMidnight_forDayShift() {
        assertThat(ShiftTimeResolver.crossesMidnight(NINE_THIRTY, SIX_THIRTY_PM)).isFalse();
        assertThat(ShiftTimeResolver.durationMinutes(NINE_THIRTY, SIX_THIRTY_PM)).isEqualTo(540);
    }

    @Test
    void shouldCrossMidnight_forNightShift() {
        assertThat(ShiftTimeResolver.crossesMidnight(NINE_PM, SIX_AM)).isTrue();
        assertThat(ShiftTimeResolver.durationMinutes(NINE_PM, SIX_AM)).isEqualTo(540);
    }

    @Test
    void shouldTreatMidnightEnd_asCrossingMidnight() {
        assertThat(ShiftTimeResolver.crossesMidnight(LocalTime.of(16, 0), LocalTime.MIDNIGHT)).isTrue();
        assertThat(ShiftTimeResolver.durationMinutes(LocalTime.of(16, 0), LocalTime.MIDNIGHT)).isEqualTo(480);
    }

    @Test
    void shouldEndNextDay_whenNightShiftStartsOnAttendanceDate() {
        ShiftTimeResolver.ShiftWindow window =
                ShiftTimeResolver.windowOn(LocalDate.of(2026, 4, 4), NINE_PM, SIX_AM, IST);

        assertThat(window.shiftDate()).isEqualTo(LocalDate.of(2026, 4, 4));
        assertThat(window.start()).isEqualTo(ZonedDateTime.of(2026, 4, 4, 21, 0, 0, 0, IST));
        assertThat(window.end()).isEqualTo(ZonedDateTime.of(2026, 4, 5, 6, 0, 0, 0, IST));
    }

    @Test
    void shouldRollIntoNextMonth_forNightShiftOnMonthEnd() {
        ShiftTimeResolver.ShiftWindow window =
                ShiftTimeResolver.windowOn(LocalDate.of(2026, 4, 30), NINE_PM, SIX_AM, IST);

        assertThat(window.end().toLocalDate()).isEqualTo(LocalDate.of(2026, 5, 1));
    }

    @Test
    void shouldRollIntoNextYear_forNightShiftOnNewYearsEve() {
        ShiftTimeResolver.ShiftWindow window =
                ShiftTimeResolver.windowOn(LocalDate.of(2026, 12, 31), NINE_PM, SIX_AM, IST);

        assertThat(window.end().toLocalDate()).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void shouldStayOnSameDay_forDayShiftWindow() {
        ShiftTimeResolver.ShiftWindow window =
                ShiftTimeResolver.windowOn(LocalDate.of(2026, 4, 4), NINE_THIRTY, SIX_THIRTY_PM, IST);

        assertThat(window.end()).isEqualTo(ZonedDateTime.of(2026, 4, 4, 18, 30, 0, 0, IST));
    }

    @Test
    void shouldRejectEqualStartAndEnd() {
        assertThatThrownBy(() -> ShiftTimeResolver.durationMinutes(NINE_PM, NINE_PM))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
