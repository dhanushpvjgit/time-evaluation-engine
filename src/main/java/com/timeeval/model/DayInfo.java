package com.timeeval.model;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Daily information supplied alongside attendance.
 * expectedWindow is optional: a day without one (e.g. a weekend) has no "inside window" time.
 */
public record DayInfo(LocalDate date,
                      DayOfWeek weekday,
                      boolean publicHoliday,
                      Duration expectedDuration,
                      TimeWindow expectedWindow) {

    public DayInfo {
        Objects.requireNonNull(date, "date is required");
        if (weekday == null) {
            weekday = date.getDayOfWeek();
        } else if (weekday != date.getDayOfWeek()) {
            throw new IllegalArgumentException(date + " is a " + date.getDayOfWeek() + ", not a " + weekday);
        }
        if (expectedDuration == null) {
            expectedDuration = Duration.ZERO;
        }
    }
}
