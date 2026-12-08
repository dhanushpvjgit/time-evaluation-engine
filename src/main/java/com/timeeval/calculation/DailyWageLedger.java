package com.timeeval.calculation;

import com.timeeval.model.Wage;

import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public final class DailyWageLedger {

    private final TreeMap<LocalDate, Map<String, Duration>> wagesByDate = new TreeMap<>();

    public void record(Wage dailyWage) {
        wagesByDate.computeIfAbsent(dailyWage.from(), date -> new HashMap<>())
                .merge(dailyWage.name(), dailyWage.duration(), Duration::plus);
    }

    /** Sum of the named wage for all days from start to end (inclusive). Days without it count as zero. */
    public Duration sum(String wageName, LocalDate start, LocalDate end) {
        return wagesByDate.subMap(start, true, end, true).values().stream()
                .map(wages -> wages.getOrDefault(wageName, Duration.ZERO))
                .reduce(Duration.ZERO, Duration::plus);
    }
}
