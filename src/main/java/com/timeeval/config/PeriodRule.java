package com.timeeval.config;

import com.timeeval.calculation.PeriodCalculation;

import java.util.Objects;

public record PeriodRule(PeriodCalculation calculation) {

    public PeriodRule {
        Objects.requireNonNull(calculation, "a period rule needs a 'calculation'");
    }
}
