package com.timeeval.io;

import com.timeeval.model.Wage;

import java.io.PrintStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Console view of the wages: one table per week (a row per day with its weekday), then weekly and monthly totals. */
public final class WageReport {

    private static final String NOT_APPLICABLE = "-";

    public void print(List<Wage> wages, PrintStream out) {
        List<Wage> daily = wages.stream().filter(WageReport::isDaily).toList();
        List<Wage> weekly = wages.stream().filter(WageReport::isWeekly).toList();
        List<Wage> monthly = wages.stream().filter(wage -> !isDaily(wage) && !isWeekly(wage)).toList();

        List<String> dailyWageNames = daily.stream().map(Wage::name).distinct().toList();
        TreeMap<LocalDate, Map<String, Wage>> dailyByDate = daily.stream().collect(Collectors.groupingBy(
                Wage::from, TreeMap::new, Collectors.toMap(Wage::name, Function.identity())));
        Map<LocalDate, List<Wage>> weeklyByStart = groupByStart(weekly);

        Set<LocalDate> weekStarts = new TreeSet<>(weeklyByStart.keySet());
        dailyByDate.keySet().forEach(date -> weekStarts.add(date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))));

        for (LocalDate weekStart : weekStarts) {
            LocalDate weekEnd = weekStart.plusDays(6);
            out.printf("%nWEEK %s to %s%n", weekStart, weekEnd);
            printDailyTable(dailyWageNames, dailyByDate.subMap(weekStart, true, weekEnd, true), out);
            printTotals(weeklyByStart.getOrDefault(weekStart, List.of()), out);
        }

        groupByStart(monthly).forEach((monthStart, monthWages) -> {
            out.printf("%nMONTH %s (%s to %s)%n", YearMonth.from(monthStart), monthStart, monthWages.get(0).to());
            printTotals(monthWages, out);
        });
    }

    private static void printDailyTable(List<String> wageNames, Map<LocalDate, Map<String, Wage>> days, PrintStream out) {
        if (days.isEmpty()) {
            return;
        }
        StringBuilder header = new StringBuilder(String.format("  %-10s  %-3s", "Date", "Day"));
        wageNames.forEach(name -> header.append(String.format("  %" + columnWidth(name) + "s", name)));
        out.println(header);

        days.forEach((date, wagesOfDay) -> {
            StringBuilder row = new StringBuilder(String.format("  %-10s  %-3s", date,
                    date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)));
            for (String name : wageNames) {
                Wage wage = wagesOfDay.get(name);
                row.append(String.format("  %" + columnWidth(name) + "s",
                        wage == null ? NOT_APPLICABLE : wage.formattedDuration()));
            }
            out.println(row);
        });
    }

    private static void printTotals(List<Wage> periodWages, PrintStream out) {
        int nameWidth = periodWages.stream().mapToInt(wage -> wage.name().length()).max().orElse(0);
        for (Wage wage : periodWages) {
            out.printf("  %-" + nameWidth + "s  %7s%n", wage.name(), wage.formattedDuration());
        }
    }

    private static TreeMap<LocalDate, List<Wage>> groupByStart(List<Wage> wages) {
        return wages.stream().collect(Collectors.groupingBy(Wage::from, TreeMap::new, Collectors.toList()));
    }

    private static int columnWidth(String wageName) {
        return Math.max(wageName.length(), 6);
    }

    private static boolean isDaily(Wage wage) {
        return wage.from().equals(wage.to());
    }

    /** A Monday-to-Sunday period; months are never exactly seven days long. */
    private static boolean isWeekly(Wage wage) {
        return ChronoUnit.DAYS.between(wage.from(), wage.to()) == 6;
    }
}
