package com.timeeval.calculation;

import com.timeeval.model.AttendanceInterval;
import com.timeeval.model.DayInfo;
import com.timeeval.model.TimeWindow;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Scenarios 1-3: attendance, daily overtime and time outside the expected window. */
class DailyCalculationsTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);
    private static final DayInfo REGULAR_DAY = new DayInfo(MONDAY, null, false, Duration.ofHours(8),
            new TimeWindow(LocalTime.of(8, 0), LocalTime.of(17, 0)));
    private static final DayInfo DAY_WITHOUT_WINDOW = new DayInfo(MONDAY, null, false, Duration.ZERO, null);

    /** Builds a day from ranges like "07:00-12:00". */
    private static DayContext day(DayInfo info, String... ranges) {
        return new DayContext(info, Arrays.stream(ranges).map(range -> {
            String[] parts = range.split("-");
            return new AttendanceInterval(info.date(), LocalTime.parse(parts[0]), LocalTime.parse(parts[1]));
        }).toList());
    }

    @Test
    void attendanceSumsIntervalsAndExcludesGaps() {
        DayContext day = day(REGULAR_DAY, "07:00-12:00", "12:30-17:30");
        assertEquals(Duration.ofHours(10), new AttendanceCalculation().calculate(day));
    }

    @Test
    void overtimeIsAttendanceAboveExpectedDuration() {
        DayContext day = day(REGULAR_DAY, "08:00-12:00", "12:30-17:45");
        assertEquals(Duration.ofMinutes(75), new OvertimeCalculation(null).calculate(day));
    }

    @Test
    void overtimeIsNeverNegative() {
        DayContext day = day(REGULAR_DAY, "08:00-14:00");
        assertEquals(Duration.ZERO, new OvertimeCalculation(null).calculate(day));
    }

    @Test
    void overtimeUsesConfiguredThresholdInsteadOfExpectedDuration() {
        DayContext day = day(REGULAR_DAY, "08:00-16:00");
        assertEquals(Duration.ofHours(2), new OvertimeCalculation(Duration.ofHours(6)).calculate(day));
    }

    @Test
    void outsideWindowCountsTimeBeforeAndAfterWindow() {
        DayContext day = day(REGULAR_DAY, "07:00-12:00", "12:30-17:30");
        assertEquals(Duration.ofMinutes(90), new OutsideWindowCalculation().calculate(day));
    }

    @Test
    void outsideWindowCountsIntervalsCompletelyOutsideWindow() {
        DayContext day = day(REGULAR_DAY, "05:00-07:00", "09:00-12:00", "18:00-19:30");
        assertEquals(Duration.ofMinutes(210), new OutsideWindowCalculation().calculate(day));
    }

    @Test
    void outsideWindowCountsAllAttendanceWhenDayHasNoWindow() {
        DayContext day = day(DAY_WITHOUT_WINDOW, "10:00-14:00");
        assertEquals(Duration.ofHours(4), new OutsideWindowCalculation().calculate(day));
    }
}
