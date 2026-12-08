package com.timeeval.config;

import com.timeeval.config.DayFilter.HolidayMode;
import com.timeeval.model.DayInfo;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which days a daily rule applies to: weekdays and public holiday modes, alone and combined. */
class DayFilterTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);

    private static DayInfo day(int offsetFromMonday, boolean publicHoliday) {
        return new DayInfo(MONDAY.plusDays(offsetFromMonday), null, publicHoliday, Duration.ofHours(8), null);
    }

    @Test
    void weekdayFilterMatchesOnlyListedWeekdays() {
        DayFilter mondayToFriday = new DayFilter(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), null);

        assertTrue(mondayToFriday.matches(day(0, false)));
        assertTrue(mondayToFriday.matches(day(4, false)));
        assertFalse(mondayToFriday.matches(day(5, false)));
        assertFalse(mondayToFriday.matches(day(6, false)));
    }

    @Test
    void holidayModesIncludeExcludeAndOnly() {
        DayInfo holiday = day(2, true);
        DayInfo regular = day(2, false);

        assertTrue(new DayFilter(null, HolidayMode.INCLUDE).matches(holiday));
        assertTrue(new DayFilter(null, HolidayMode.INCLUDE).matches(regular));
        assertFalse(new DayFilter(null, HolidayMode.EXCLUDE).matches(holiday));
        assertTrue(new DayFilter(null, HolidayMode.EXCLUDE).matches(regular));
        assertTrue(new DayFilter(null, HolidayMode.ONLY).matches(holiday));
        assertFalse(new DayFilter(null, HolidayMode.ONLY).matches(regular));
    }

    @Test
    void weekdayAndHolidayModeMustBothMatch() {
        // "Sunday work": Sundays that are not public holidays
        DayFilter sundayWork = new DayFilter(EnumSet.of(DayOfWeek.SUNDAY), HolidayMode.EXCLUDE);

        assertTrue(sundayWork.matches(day(6, false)));
        assertFalse(sundayWork.matches(day(6, true)));   // Sunday holiday: holiday wage only
        assertFalse(sundayWork.matches(day(2, false)));  // not a Sunday
        assertFalse(sundayWork.matches(day(2, true)));
    }

}
