package com.timeeval.calculation;

import com.timeeval.model.Wage;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Weekly and monthly calculations working on already computed daily wages. */
class PeriodCalculationsTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);
    private static final LocalDate SUNDAY = MONDAY.plusDays(6);

    private static PeriodContext week(Wage... dailyWages) {
        DailyWageLedger ledger = new DailyWageLedger();
        for (Wage wage : dailyWages) {
            ledger.record(wage);
        }
        return new PeriodContext(MONDAY, SUNDAY, ledger);
    }

    private static Wage daily(String name, int dayOffset, int hours) {
        LocalDate date = MONDAY.plusDays(dayOffset);
        return new Wage(name, date, date, Duration.ofHours(hours));
    }

    @Test
    void sumAddsTheWageOverAllDaysOfThePeriod() {
        PeriodContext period = week(daily("ATTENDANCE", 0, 8), daily("ATTENDANCE", 1, 9), daily("ATTENDANCE", 5, 4));

        assertEquals(Duration.ofHours(21), new SumCalculation("ATTENDANCE").calculate(period));
    }

    @Test
    void excessIsReducedByDailyOvertime() {
        // 46 h attended, 2 h already counted as daily overtime -> 6 - 2 = 4 h left
        PeriodContext period = week(
                daily("ATTENDANCE", 0, 9), daily("ATTENDANCE", 1, 9), daily("ATTENDANCE", 2, 8),
                daily("ATTENDANCE", 3, 8), daily("ATTENDANCE", 4, 8), daily("ATTENDANCE", 5, 4),
                daily("DAILY_OVERTIME", 0, 1), daily("DAILY_OVERTIME", 1, 1));

        assertEquals(Duration.ofHours(4), excessOver40(period));
    }

    @Test
    void excessNeverBecomesNegativeWhenDailyOvertimeIsLarger() {
        // 41 h attended (1 h over), but 5 h of daily overtime was already counted
        PeriodContext period = week(
                daily("ATTENDANCE", 0, 11), daily("ATTENDANCE", 1, 10), daily("ATTENDANCE", 2, 8),
                daily("ATTENDANCE", 3, 6), daily("ATTENDANCE", 4, 6),
                daily("DAILY_OVERTIME", 0, 3), daily("DAILY_OVERTIME", 1, 2));

        assertEquals(Duration.ZERO, excessOver40(period));
    }

    private static Duration excessOver40(PeriodContext period) {
        return new ThresholdExcessCalculation("ATTENDANCE", Duration.ofHours(40), List.of("DAILY_OVERTIME"))
                .calculate(period);
    }
}
