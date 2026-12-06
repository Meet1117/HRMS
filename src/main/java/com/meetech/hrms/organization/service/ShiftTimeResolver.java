package com.meetech.hrms.organization.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * The ONE place for shift time maths (CLAUDE.md: night-shift logic lives in ShiftTimeResolver).
 *
 * <p>Business rule (Development Plan §4.5): a shift belongs to the date it <b>starts</b> on. A night
 * shift 21:00–06:00 on 4-Apr runs from 4-Apr 21:00 to 5-Apr 06:00, and its attendance date is 4-Apr.
 * Step 9 adds "which shift date does a punch belong to" here as well.
 */
public final class ShiftTimeResolver {

    private static final long MINUTES_PER_DAY = Duration.ofDays(1).toMinutes();

    private ShiftTimeResolver() {
    }

    /** True when the shift ends on the next calendar day (end time before start time). */
    public static boolean crossesMidnight(LocalTime start, LocalTime end) {
        requireDistinct(start, end);
        return end.isBefore(start);
    }

    /** Length of the shift in minutes, e.g. 21:00–06:00 → 540. */
    public static int durationMinutes(LocalTime start, LocalTime end) {
        requireDistinct(start, end);
        long minutes = Duration.between(start, end).toMinutes();
        return (int) (minutes > 0 ? minutes : minutes + MINUTES_PER_DAY);
    }

    /**
     * The real start and end of a shift that starts on {@code shiftDate} (the attendance date), in
     * the branch's time zone. A night shift ends on the following day.
     */
    public static ShiftWindow windowOn(LocalDate shiftDate, LocalTime start, LocalTime end, ZoneId zone) {
        ZonedDateTime from = ZonedDateTime.of(shiftDate, start, zone);
        LocalDate endDate = crossesMidnight(start, end) ? shiftDate.plusDays(1) : shiftDate;
        return new ShiftWindow(shiftDate, from, ZonedDateTime.of(endDate, end, zone));
    }

    /**
     * @param shiftDate the attendance date (= the date the shift starts)
     * @param start     when the shift starts
     * @param end       when the shift ends (next day for night shifts)
     */
    public record ShiftWindow(LocalDate shiftDate, ZonedDateTime start, ZonedDateTime end) {
    }

    private static void requireDistinct(LocalTime start, LocalTime end) {
        if (start == null || end == null || start.equals(end)) {
            throw new IllegalArgumentException("A shift needs different start and end times");
        }
    }
}
