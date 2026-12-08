package com.timeeval.config;

import com.timeeval.calculation.DailyCalculation;

import java.util.Objects;

public record DailyRule(DayFilter appliesTo, DailyCalculation calculation) {

    public DailyRule {
        appliesTo = appliesTo == null ? DayFilter.ALL_DAYS : appliesTo;
        Objects.requireNonNull(calculation, "a daily rule needs a 'calculation'");
    }
}
