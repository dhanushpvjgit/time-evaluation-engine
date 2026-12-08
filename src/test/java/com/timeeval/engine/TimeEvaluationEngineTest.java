package com.timeeval.engine;

import com.timeeval.calculation.AttendanceCalculation;
import com.timeeval.calculation.OvertimeCalculation;
import com.timeeval.calculation.SumCalculation;
import com.timeeval.calculation.ThresholdExcessCalculation;
import com.timeeval.config.DailyRule;
import com.timeeval.config.DayFilter;
import com.timeeval.config.DayFilter.HolidayMode;
import com.timeeval.config.PeriodRule;
import com.timeeval.config.RuleConfiguration;
import com.timeeval.model.AttendanceInterval;
import com.timeeval.model.DayInfo;
import com.timeeval.model.Wage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scenarios 4 and 5 plus period aggregation, evaluated end to end through the engine. */
class TimeEvaluationEngineTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);
    private static final LocalDate SUNDAY = MONDAY.plusDays(6);

    private static final DayFilter MONDAY_TO_FRIDAY = new DayFilter(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), null);

    /** The rule set described in the scenario 5 examples (plus Sunday/holiday rules for scenario 4). */
    private static RuleConfiguration scenarioRules() {
        Map<String, DailyRule> daily = new LinkedHashMap<>();
        daily.put("ATTENDANCE", new DailyRule(null, new AttendanceCalculation()));
        daily.put("DAILY_OVERTIME", new DailyRule(MONDAY_TO_FRIDAY, new OvertimeCalculation(Duration.ofHours(8))));
        daily.put("SUNDAY_WORK", new DailyRule(
                new DayFilter(EnumSet.of(DayOfWeek.SUNDAY), HolidayMode.EXCLUDE), new AttendanceCalculation()));
        daily.put("PUBLIC_HOLIDAY_WORK", new DailyRule(
                new DayFilter(null, HolidayMode.ONLY), new AttendanceCalculation()));

        Map<String, PeriodRule> weekly = Map.of("WEEKLY_OVERTIME", new PeriodRule(
                new ThresholdExcessCalculation("ATTENDANCE", Duration.ofHours(40), List.of("DAILY_OVERTIME"))));

        Map<String, PeriodRule> monthly = Map.of("MONTHLY_ATTENDANCE", new PeriodRule(new SumCalculation("ATTENDANCE")));
        return new RuleConfiguration(daily, weekly, monthly);
    }

    private static DayInfo day(LocalDate date, boolean publicHoliday) {
        return new DayInfo(date, null, publicHoliday, Duration.ofHours(8), null);
    }

    /** One interval starting 08:00 of the given length, or none for 0 hours. */
    private static List<AttendanceInterval> worked(LocalDate date, int hours) {
        return hours == 0 ? List.of() : List.of(new AttendanceInterval(date, LocalTime.of(8, 0), LocalTime.of(8 + hours, 0)));
    }

    private static Optional<Duration> wage(List<Wage> wages, String name, LocalDate from) {
        return wages.stream()
                .filter(wage -> wage.name().equals(name) && wage.from().equals(from))
                .map(Wage::duration)
                .findFirst();
    }

    private static Duration totalOf(List<Wage> wages, String name) {
        return wages.stream().filter(wage -> wage.name().equals(name))
                .map(Wage::duration).reduce(Duration.ZERO, Duration::plus);
    }

    @ParameterizedTest(name = "Example {0}")
    @CsvSource({
            "A, 10, 10, 8, 8, 6, 0, 0, 4, 0",
            "B,  9,  9, 8, 8, 8, 4, 0, 2, 4"
    })
    void weeklyOvertimeIsReducedByDailyOvertime(String example, int mon, int tue, int wed, int thu, int fri,
                                                int sat, int sun, int expectedDailyOvertime, int expectedWeeklyOvertime) {
        int[] hoursPerDay = {mon, tue, wed, thu, fri, sat, sun};
        List<DayInfo> days = new ArrayList<>();
        List<AttendanceInterval> attendance = new ArrayList<>();
        for (int i = 0; i < hoursPerDay.length; i++) {
            LocalDate date = MONDAY.plusDays(i);
            days.add(day(date, false));
            attendance.addAll(worked(date, hoursPerDay[i]));
        }

        List<Wage> wages = new TimeEvaluationEngine(scenarioRules()).evaluate(attendance, days);

        assertEquals(Duration.ofHours(expectedDailyOvertime), totalOf(wages, "DAILY_OVERTIME"));
        assertEquals(Optional.of(Duration.ofHours(expectedWeeklyOvertime)), wage(wages, "WEEKLY_OVERTIME", MONDAY));
        // Daily overtime itself stays unchanged by the reconciliation
        assertEquals(Optional.of(Duration.ofHours(Math.max(0, mon - 8))), wage(wages, "DAILY_OVERTIME", MONDAY));
    }

    @Test
    void sundayWorkOnRegularSundayProducesOnlySundayWage() {
        List<Wage> wages = new TimeEvaluationEngine(scenarioRules())
                .evaluate(worked(SUNDAY, 4), List.of(day(SUNDAY, false)));

        assertEquals(Optional.of(Duration.ofHours(4)), wage(wages, "SUNDAY_WORK", SUNDAY));
        assertTrue(wage(wages, "PUBLIC_HOLIDAY_WORK", SUNDAY).isEmpty());
    }

    @Test
    void sundayThatIsAlsoPublicHolidayProducesOnlyHolidayWage() {
        List<Wage> wages = new TimeEvaluationEngine(scenarioRules())
                .evaluate(worked(SUNDAY, 4), List.of(day(SUNDAY, true)));

        assertEquals(Optional.of(Duration.ofHours(4)), wage(wages, "PUBLIC_HOLIDAY_WORK", SUNDAY));
        assertTrue(wage(wages, "SUNDAY_WORK", SUNDAY).isEmpty());
    }

    @Test
    void weekdayPublicHolidayProducesHolidayWage() {
        LocalDate wednesday = MONDAY.plusDays(2);
        List<Wage> wages = new TimeEvaluationEngine(scenarioRules())
                .evaluate(worked(wednesday, 3), List.of(day(wednesday, true)));

        assertEquals(Optional.of(Duration.ofHours(3)), wage(wages, "PUBLIC_HOLIDAY_WORK", wednesday));
        assertTrue(wage(wages, "SUNDAY_WORK", wednesday).isEmpty());
    }

    @Test
    void monthlyAggregationIsSplitByCalendarMonth() {
        LocalDate lastOfJanuary = LocalDate.of(2026, 1, 30);
        LocalDate firstOfFebruary = LocalDate.of(2026, 2, 2);
        List<AttendanceInterval> attendance = new ArrayList<>(worked(lastOfJanuary, 7));
        attendance.addAll(worked(firstOfFebruary, 5));

        List<Wage> wages = new TimeEvaluationEngine(scenarioRules())
                .evaluate(attendance, List.of(day(lastOfJanuary, false), day(firstOfFebruary, false)));

        assertEquals(Optional.of(Duration.ofHours(7)), wage(wages, "MONTHLY_ATTENDANCE", LocalDate.of(2026, 1, 1)));
        assertEquals(Optional.of(Duration.ofHours(5)), wage(wages, "MONTHLY_ATTENDANCE", LocalDate.of(2026, 2, 1)));
    }

    @Test
    void periodRuleReferencingUnknownDailyWageIsRejected() {
        Map<String, PeriodRule> weekly = Map.of("BROKEN", new PeriodRule(new SumCalculation("DOES_NOT_EXIST")));
        assertThrows(IllegalArgumentException.class, () -> new RuleConfiguration(Map.of(), weekly, null));
    }

    @Test
    void attendanceWithoutDailyInformationIsRejected() {
        TimeEvaluationEngine engine = new TimeEvaluationEngine(scenarioRules());
        assertThrows(IllegalArgumentException.class, () -> engine.evaluate(worked(MONDAY, 8), List.of()));
    }

    @Test
    void weeklyOvertimeIsZeroWhenWeekStaysBelowThreshold() {
        // 10 h on Monday gives 2 h daily overtime, but the week has only 34 h: nothing is left for the weekly wage
        int[] hoursPerDay = {10, 8, 8, 8, 0, 0, 0};

        List<Wage> wages = evaluateWeek(hoursPerDay);

        assertEquals(Optional.of(Duration.ofHours(2)), wage(wages, "DAILY_OVERTIME", MONDAY));
        assertEquals(Optional.of(Duration.ZERO), wage(wages, "WEEKLY_OVERTIME", MONDAY));
    }

    @Test
    void holidayBelowExpectedDurationProducesNoDailyOvertime() {
        // Daily overtime without a fixed threshold uses each day's expected duration (8 h, also on holidays)
        Map<String, DailyRule> daily = new LinkedHashMap<>();
        daily.put("DAILY_OVERTIME", new DailyRule(MONDAY_TO_FRIDAY, new OvertimeCalculation(null)));
        daily.put("PUBLIC_HOLIDAY_WORK", new DailyRule(new DayFilter(null, HolidayMode.ONLY), new AttendanceCalculation()));
        LocalDate wednesday = MONDAY.plusDays(2);

        List<Wage> wages = new TimeEvaluationEngine(new RuleConfiguration(daily, null, null))
                .evaluate(worked(wednesday, 3), List.of(day(wednesday, true)));

        assertEquals(Optional.of(Duration.ZERO), wage(wages, "DAILY_OVERTIME", wednesday));
        assertEquals(Optional.of(Duration.ofHours(3)), wage(wages, "PUBLIC_HOLIDAY_WORK", wednesday));
    }

    private static List<Wage> evaluateWeek(int[] hoursPerDay) {
        List<DayInfo> days = new ArrayList<>();
        List<AttendanceInterval> attendance = new ArrayList<>();
        for (int i = 0; i < hoursPerDay.length; i++) {
            LocalDate date = MONDAY.plusDays(i);
            days.add(day(date, false));
            attendance.addAll(worked(date, hoursPerDay[i]));
        }
        return new TimeEvaluationEngine(scenarioRules()).evaluate(attendance, days);
    }
}
