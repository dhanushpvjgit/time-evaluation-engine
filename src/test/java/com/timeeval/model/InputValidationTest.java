package com.timeeval.model;

import com.timeeval.engine.TimeEvaluationEngine;
import com.timeeval.config.RuleConfiguration;
import com.timeeval.io.JsonLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;

/** Invalid input must fail fast with a clear error instead of producing wrong wages. */
class InputValidationTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 1, 5);

    @Test
    void intervalEndingBeforeItStartsIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new AttendanceInterval(MONDAY, LocalTime.of(17, 0), LocalTime.of(8, 0)));
    }

    @Test
    void weekdayThatDoesNotMatchTheDateIsRejected() {
        // 2026-01-05 is a Monday
        assertThrows(IllegalArgumentException.class,
                () -> new DayInfo(MONDAY, DayOfWeek.TUESDAY, false, Duration.ofHours(8), null));
    }

    @Test
    void duplicateDailyInformationIsRejected() {
        DayInfo day = new DayInfo(MONDAY, null, false, Duration.ofHours(8), null);
        TimeEvaluationEngine engine = new TimeEvaluationEngine(new RuleConfiguration(Map.of(), Map.of(), Map.of()));
        assertThrows(IllegalArgumentException.class, () -> engine.evaluate(List.of(), List.of(day, day)));
    }

    @Test
    void malformedTimeInInputFileIsRejected(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("attendance.json");
        Files.writeString(file, """
                [ { "date": "2026-01-05", "start": "25:99", "end": "17:00" } ]
                """);
        assertThrows(IOException.class, () -> new JsonLoader().loadAttendance(file));
    }

    @Test
    void unknownFieldInRuleFileIsRejected(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("rules.json");
        Files.writeString(file, """
                { "daily": { "ATTENDANCE": { "calculation": { "type": "attendance" }, "appliesToo": {} } } }
                """);
        assertThrows(IOException.class, () -> new JsonLoader().loadRules(file));
    }
}
