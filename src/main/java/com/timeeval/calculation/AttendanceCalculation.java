package com.timeeval.calculation;

import java.time.Duration;

/** Scenario 1 (and the basis of Sunday/holiday wages): total attended time of the day. */
public record AttendanceCalculation() implements DailyCalculation {

    @Override
    public Duration calculate(DayContext day) {
        return day.attendance();
    }
}
