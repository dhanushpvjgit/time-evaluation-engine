package com.timeeval.calculation;

import java.time.Duration;
import java.time.LocalDate;

public record PeriodContext(LocalDate start, LocalDate end, DailyWageLedger dailyWages) {

    public Duration total(String dailyWageName) {
        return dailyWages.sum(dailyWageName, start, end);
    }
}
