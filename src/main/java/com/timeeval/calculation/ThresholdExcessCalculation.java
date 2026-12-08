package com.timeeval.calculation;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Scenario 5: time above a period threshold, reduced by wages already paid out elsewhere.
 * Example: weekly overtime = max(0, weekly ATTENDANCE - 40h - weekly DAILY_OVERTIME).
 * The daily wages listed in reduceBy are only read, never changed.
 */
public record ThresholdExcessCalculation(String source, Duration threshold, List<String> reduceBy)
        implements PeriodCalculation {

    public ThresholdExcessCalculation {
        Objects.requireNonNull(source, "excessOverThreshold needs a 'source' daily wage");
        Objects.requireNonNull(threshold, "excessOverThreshold needs a 'threshold'");
        reduceBy = reduceBy == null ? List.of() : List.copyOf(reduceBy);
    }

    @Override
    public Duration calculate(PeriodContext period) {
        Duration excess = period.total(source).minus(threshold);
        for (String alreadyCounted : reduceBy) {
            excess = excess.minus(period.total(alreadyCounted));
        }
        return excess.isNegative() ? Duration.ZERO : excess;
    }

    @Override
    public Set<String> referencedDailyWages() {
        Set<String> names = new HashSet<>(reduceBy);
        names.add(source);
        return names;
    }
}
