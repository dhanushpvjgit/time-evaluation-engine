package com.timeeval.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public record AttendanceInterval(LocalDate date, LocalTime start, LocalTime end) {

    public AttendanceInterval {
        Objects.requireNonNull(date, "date is required");
        Objects.requireNonNull(start, "start is required");
        Objects.requireNonNull(end, "end is required");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Interval end must be after start on " + date + ": " + start + "-" + end);
        }
    }

    public Duration duration() {
        return Duration.between(start, end);
    }
}
