package com.timeeval.engine;

import com.timeeval.calculation.DailyWageLedger;
import com.timeeval.calculation.DayContext;
import com.timeeval.calculation.PeriodContext;
import com.timeeval.config.PeriodType;
import com.timeeval.config.RuleConfiguration;
import com.timeeval.model.AttendanceInterval;
import com.timeeval.model.DayInfo;
import com.timeeval.model.Wage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Evaluates attendance against a rule configuration in two phases:
 * 1. daily rules run per day on raw attendance,
 * 2. period rules (weekly, monthly) run per period on the daily results.
 * The engine knows no business rule itself; all behaviour comes from the configuration.
 */
public final class TimeEvaluationEngine {

    private final RuleConfiguration rules;

    public TimeEvaluationEngine(RuleConfiguration rules) {
        this.rules = Objects.requireNonNull(rules);
    }

    public List<Wage> evaluate(List<AttendanceInterval> attendance, List<DayInfo> days) {
        Map<LocalDate, List<AttendanceInterval>> intervalsByDate = groupByDate(attendance, days);
        List<DayInfo> sortedDays = days.stream().sorted(Comparator.comparing(DayInfo::date)).toList();

        DailyWageLedger ledger = new DailyWageLedger();
        List<Wage> wages = new ArrayList<>(evaluateDays(sortedDays, intervalsByDate, ledger));
        for (PeriodType period : PeriodType.values()) {
            wages.addAll(evaluatePeriods(period, sortedDays, ledger));
        }
        return wages;
    }

    private List<Wage> evaluateDays(List<DayInfo> days,
                                    Map<LocalDate, List<AttendanceInterval>> intervalsByDate,
                                    DailyWageLedger ledger) {
        List<Wage> wages = new ArrayList<>();
        for (DayInfo day : days) {
            DayContext context = new DayContext(day, intervalsByDate.getOrDefault(day.date(), List.of()));
            rules.daily().forEach((wageName, rule) -> {
                if (rule.appliesTo().matches(day)) {
                    Wage wage = new Wage(wageName, day.date(), day.date(), rule.calculation().calculate(context));
                    ledger.record(wage);
                    wages.add(wage);
                }
            });
        }
        return wages;
    }

    /** Runs period rules once per full week (Monday-Sunday) or calendar month. */
    private List<Wage> evaluatePeriods(PeriodType period, List<DayInfo> days, DailyWageLedger ledger) {
        if (rules.rulesFor(period).isEmpty()) {
            return List.of();
        }
        Set<LocalDate> periodStarts = days.stream()
                .map(day -> period.startOf(day.date()))
                .collect(Collectors.toCollection(TreeSet::new));

        List<Wage> wages = new ArrayList<>();
        for (LocalDate start : periodStarts) {
            PeriodContext context = new PeriodContext(start, period.endOf(start), ledger);
            rules.rulesFor(period).forEach((wageName, rule) ->
                    wages.add(new Wage(wageName, context.start(), context.end(), rule.calculation().calculate(context))));
        }
        return wages;
    }

    /** Groups intervals per day and rejects attendance on days without daily information. */
    private static Map<LocalDate, List<AttendanceInterval>> groupByDate(List<AttendanceInterval> attendance,
                                                                        List<DayInfo> days) {
        Map<LocalDate, DayInfo> daysByDate = days.stream()
                .collect(Collectors.toMap(DayInfo::date, Function.identity(), (first, duplicate) -> {
                    throw new IllegalArgumentException("Duplicate daily information for " + first.date());
                }));
        for (AttendanceInterval interval : attendance) {
            if (!daysByDate.containsKey(interval.date())) {
                throw new IllegalArgumentException("No daily information for attendance on " + interval.date());
            }
        }
        return attendance.stream().collect(Collectors.groupingBy(AttendanceInterval::date));
    }
}
