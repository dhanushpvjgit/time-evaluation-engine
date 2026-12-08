package com.timeeval.config;

import com.timeeval.model.DayInfo;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

/**
 * Decides on which days a daily rule produces a wage.
 * Omitted fields mean "no restriction": all weekdays, holidays included.
 */
public record DayFilter(Set<DayOfWeek> weekdays, HolidayMode publicHoliday) {

    public static final DayFilter ALL_DAYS = new DayFilter(null, null);

    public enum HolidayMode {
        /** Holidays and regular days both match. */
        INCLUDE,
        /** Only non-holidays match. */
        EXCLUDE,
        /** Only public holidays match. */
        ONLY
    }

    public DayFilter {
        weekdays = (weekdays == null || weekdays.isEmpty()) ? EnumSet.allOf(DayOfWeek.class) : EnumSet.copyOf(weekdays);
        publicHoliday = publicHoliday == null ? HolidayMode.INCLUDE : publicHoliday;
    }

    public boolean matches(DayInfo day) {
        boolean holidayMatches = switch (publicHoliday) {
            case INCLUDE -> true;
            case EXCLUDE -> !day.publicHoliday();
            case ONLY -> day.publicHoliday();
        };
        return holidayMatches && weekdays.contains(day.weekday());
    }
}
