package com.timeeval.io;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.timeeval.config.RuleConfiguration;
import com.timeeval.model.AttendanceInterval;
import com.timeeval.model.DayInfo;
import com.timeeval.model.Wage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Reads the three input files and writes the result. The only class that knows about JSON files.
 * Dates use "2026-01-05", times "08:00", durations ISO-8601 such as "PT8H" or "PT7H30M".
 */
public final class JsonLoader {

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    public List<AttendanceInterval> loadAttendance(Path file) throws IOException {
        return mapper.readValue(file.toFile(), new TypeReference<>() { });
    }

    public List<DayInfo> loadDailyInformation(Path file) throws IOException {
        return mapper.readValue(file.toFile(), new TypeReference<>() { });
    }

    public RuleConfiguration loadRules(Path file) throws IOException {
        return mapper.readValue(file.toFile(), RuleConfiguration.class);
    }

    public void writeWages(List<Wage> wages, Path file) throws IOException {
        mapper.writeValue(file.toFile(), wages);
    }
}
