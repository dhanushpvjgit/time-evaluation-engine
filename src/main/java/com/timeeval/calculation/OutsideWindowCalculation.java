package com.timeeval.calculation;

import com.timeeval.model.TimeWindow;

import java.time.Duration;

/**
 * Scenario 3: attendance outside the expected working window.
 * If the day has no window, all attendance counts as outside.
 */
public record OutsideWindowCalculation() implements DailyCalculation {

    @Override
    public Duration calculate(DayContext day) {
        TimeWindow window = day.info().expectedWindow();
        if (window == null) {
            return day.attendance();
        }
        return day.attendance().minus(day.attendanceWithin(window));
    }
}
