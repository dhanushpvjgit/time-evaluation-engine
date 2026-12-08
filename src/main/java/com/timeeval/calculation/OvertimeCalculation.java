package com.timeeval.calculation;

import java.time.Duration;

/**
 * Scenario 2: attendance exceeding a threshold, never negative.
 * The threshold is optional; without it the day's expected working duration is used.
 */
public record OvertimeCalculation(Duration threshold) implements DailyCalculation {

    @Override
    public Duration calculate(DayContext day) {
        Duration limit = threshold != null ? threshold : day.info().expectedDuration();
        Duration excess = day.attendance().minus(limit);
        return excess.isNegative() ? Duration.ZERO : excess;
    }
}
