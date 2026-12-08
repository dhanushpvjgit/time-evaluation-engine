package com.timeeval.io;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.timeeval.config.RuleConfiguration;
import com.timeeval.engine.TimeEvaluationEngine;
import com.timeeval.model.Wage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies that the shipped example files load and produce the documented results. */
class JsonLoaderTest {

    private static final Path EXAMPLES = Path.of("examples");
    private final JsonLoader loader = new JsonLoader();

    private List<Wage> evaluateExamples() throws IOException {
        RuleConfiguration rules = loader.loadRules(EXAMPLES.resolve("rules.json"));
        return new TimeEvaluationEngine(rules).evaluate(
                loader.loadAttendance(EXAMPLES.resolve("attendance.json")),
                loader.loadDailyInformation(EXAMPLES.resolve("daily-info.json")));
    }

    private static Duration wage(List<Wage> wages, String name, String from) {
        return wages.stream()
                .filter(wage -> wage.name().equals(name) && wage.from().equals(LocalDate.parse(from)))
                .map(Wage::duration)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing wage " + name + " for " + from));
    }

    private static Duration weekTotal(List<Wage> wages, String name, String monday) {
        LocalDate start = LocalDate.parse(monday);
        return wages.stream()
                .filter(wage -> wage.name().equals(name) && wage.from().equals(wage.to())
                        && !wage.from().isBefore(start) && wage.from().isBefore(start.plusDays(7)))
                .map(Wage::duration)
                .reduce(Duration.ZERO, Duration::plus);
    }

    @Test
    void exampleFilesReproduceScenarioFiveResults() throws IOException {
        List<Wage> wages = evaluateExamples();

        // Week 1 = Example A, week 2 = Example B
        assertEquals(Duration.ofHours(4), weekTotal(wages, "DAILY_OVERTIME", "2026-01-05"));
        assertEquals(Duration.ZERO, wage(wages, "WEEKLY_OVERTIME", "2026-01-05"));
        assertEquals(Duration.ofHours(2), weekTotal(wages, "DAILY_OVERTIME", "2026-01-12"));
        assertEquals(Duration.ofHours(4), wage(wages, "WEEKLY_OVERTIME", "2026-01-12"));
    }

    @Test
    void exampleFilesCoverWindowSundayAndHolidayScenarios() throws IOException {
        List<Wage> wages = evaluateExamples();

        assertEquals(Duration.ofMinutes(97), wage(wages, "OUTSIDE_WINDOW", "2026-01-19"));      // 06:23 start
        assertEquals(Duration.ofMinutes(208), wage(wages, "PUBLIC_HOLIDAY_WORK", "2026-01-21")); // weekday holiday
        assertEquals(Duration.ofMinutes(227), wage(wages, "SUNDAY_WORK", "2026-01-25"));         // regular Sunday

        // Sunday/holiday use the standard 8 h and 08:00-17:00 window: work inside it is not outside-window time,
        // and a holiday below 8 h produces no daily overtime
        assertEquals(Duration.ZERO, wage(wages, "OUTSIDE_WINDOW", "2026-01-25"));
        assertEquals(Duration.ZERO, wage(wages, "OUTSIDE_WINDOW", "2026-01-21"));
        assertEquals(Duration.ZERO, wage(wages, "DAILY_OVERTIME", "2026-01-21"));
        assertEquals(Duration.ofMinutes(116), weekTotal(wages, "DAILY_OVERTIME", "2026-01-19"));

        // Sunday that is also a public holiday: only the holiday wage
        assertEquals(Duration.ofMinutes(150), wage(wages, "PUBLIC_HOLIDAY_WORK", "2026-02-01"));
        assertFalse(wages.stream().anyMatch(wage -> wage.name().equals("SUNDAY_WORK")
                && wage.from().equals(LocalDate.parse("2026-02-01"))));
    }

    @Test
    void exampleFilesProduceWeeklyOvertimeAcrossMonthBoundary() throws IOException {
        List<Wage> wages = evaluateExamples();

        // Week 4 (26 Jan - 1 Feb): 49:35 attended, 2:05 daily overtime, so 7:30 weekly overtime remains
        assertEquals(Duration.ofMinutes(125), weekTotal(wages, "DAILY_OVERTIME", "2026-01-26"));
        assertEquals(Duration.ofMinutes(450), wage(wages, "WEEKLY_OVERTIME", "2026-01-26"));
        // The same week is split between January and February in the monthly totals
        assertEquals(Duration.ofMinutes(174 * 60 + 23), wage(wages, "MONTHLY_ATTENDANCE", "2026-01-01"));
        assertEquals(Duration.ofMinutes(150), wage(wages, "MONTHLY_ATTENDANCE", "2026-02-01"));
    }

    @Test
    void unknownCalculationTypeIsRejected(@TempDir Path tempDir) throws IOException {
        Path rules = tempDir.resolve("rules.json");
        Files.writeString(rules, """
                { "daily": { "X": { "calculation": { "type": "doesNotExist" } } } }
                """);
        assertThrows(IOException.class, () -> loader.loadRules(rules));
    }

    @Test
    void writtenWagesContainNameDatesAndIsoDuration(@TempDir Path tempDir) throws IOException {
        Path output = tempDir.resolve("result.json");
        List<Wage> wages = List.of(
                new Wage("PUBLIC_HOLIDAY_WORK", LocalDate.of(2026, 1, 21), LocalDate.of(2026, 1, 21), Duration.ofMinutes(208)),
                new Wage("WEEKLY_OVERTIME", LocalDate.of(2026, 1, 19), LocalDate.of(2026, 1, 25), Duration.ZERO));

        loader.writeWages(wages, output);

        JsonNode json = new ObjectMapper().readTree(output.toFile());
        assertEquals(2, json.size());
        assertEquals("PUBLIC_HOLIDAY_WORK", json.get(0).get("name").asText());
        assertEquals("2026-01-21", json.get(0).get("from").asText());
        assertEquals("2026-01-21", json.get(0).get("to").asText());
        assertEquals("PT3H28M", json.get(0).get("duration").asText());
        assertEquals("2026-01-19", json.get(1).get("from").asText());
        assertEquals("2026-01-25", json.get(1).get("to").asText());
        assertEquals("PT0S", json.get(1).get("duration").asText());
    }

    @Test
    void newRulesCanBeDefinedInTheConfigurationWithoutChangingCode(@TempDir Path tempDir) throws IOException {
        // A rule set the example file does not contain: Saturday work, a weekly sum and a 6 h overtime threshold
        Path rulesFile = tempDir.resolve("custom-rules.json");
        Files.writeString(rulesFile, """
                {
                  "daily": {
                    "ATTENDANCE":     { "calculation": { "type": "attendance" } },
                    "SATURDAY_WORK":  { "appliesTo": { "weekdays": ["SATURDAY"] }, "calculation": { "type": "attendance" } },
                    "OVER_SIX_HOURS": { "calculation": { "type": "overtime", "threshold": "PT6H" } }
                  },
                  "weekly": {
                    "WEEKLY_ATTENDANCE": { "calculation": { "type": "sum", "source": "ATTENDANCE" } }
                  }
                }
                """);
        RuleConfiguration rules = loader.loadRules(rulesFile);

        List<Wage> wages = new TimeEvaluationEngine(rules).evaluate(
                loader.loadAttendance(EXAMPLES.resolve("attendance.json")),
                loader.loadDailyInformation(EXAMPLES.resolve("daily-info.json")));

        assertEquals(Duration.ofHours(4), wage(wages, "SATURDAY_WORK", "2026-01-17"));
        assertTrue(wages.stream().noneMatch(wage -> wage.name().equals("SATURDAY_WORK")
                && wage.from().equals(LocalDate.parse("2026-01-18"))));          // Sunday: filter does not match
        assertEquals(Duration.ofHours(4), wage(wages, "OVER_SIX_HOURS", "2026-01-05")); // 10 h - 6 h
        assertEquals(Duration.ofHours(42), wage(wages, "WEEKLY_ATTENDANCE", "2026-01-05"));
    }
}
