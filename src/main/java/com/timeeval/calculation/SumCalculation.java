package com.timeeval.calculation;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

public record SumCalculation(String source) implements PeriodCalculation {

    public SumCalculation {
        Objects.requireNonNull(source, "sum calculation needs a 'source' daily wage");
    }

    @Override
    public Duration calculate(PeriodContext period) {
        return period.total(source);
    }

    @Override
    public Set<String> referencedDailyWages() {
        return Set.of(source);
    }
}
