package com.timeeval;

import com.timeeval.config.RuleConfiguration;
import com.timeeval.engine.TimeEvaluationEngine;
import com.timeeval.io.JsonLoader;
import com.timeeval.io.WageReport;
import com.timeeval.model.AttendanceInterval;
import com.timeeval.model.DayInfo;
import com.timeeval.model.Wage;

import java.nio.file.Path;
import java.util.List;

/**
 * Command-line entry point: evaluates the input files and writes the wages as JSON (the main output),
 * plus a readable report on the console.
 * Usage: App [attendance.json daily-info.json rules.json [output.json]]
 * Without arguments the files in ./examples are used; the output defaults to ./result.json.
 */
public final class App {

    private static final String DEFAULT_OUTPUT = "result.json";

    public static void main(String[] args) throws Exception {
        if (args.length != 0 && args.length != 3 && args.length != 4) {
            System.err.println("Usage: App [attendance.json daily-info.json rules.json [output.json]]");
            System.exit(1);
        }
        Path attendanceFile = Path.of(args.length > 0 ? args[0] : "examples/attendance.json");
        Path dailyInfoFile = Path.of(args.length > 0 ? args[1] : "examples/daily-info.json");
        Path rulesFile = Path.of(args.length > 0 ? args[2] : "examples/rules.json");

        JsonLoader loader = new JsonLoader();
        List<AttendanceInterval> attendance = loader.loadAttendance(attendanceFile);
        List<DayInfo> days = loader.loadDailyInformation(dailyInfoFile);
        RuleConfiguration rules = loader.loadRules(rulesFile);

        List<Wage> wages = new TimeEvaluationEngine(rules).evaluate(attendance, days);
        Path outputFile = Path.of(args.length == 4 ? args[3] : DEFAULT_OUTPUT);
        loader.writeWages(wages, outputFile);

        new WageReport().print(wages, System.out);
        System.out.println("\nWages written to " + outputFile);
    }
}
