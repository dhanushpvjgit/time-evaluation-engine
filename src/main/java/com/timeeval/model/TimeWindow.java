package com.timeeval.model;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Objects;

public record TimeWindow(LocalTime start, LocalTime end) {

    public TimeWindow {
        Objects.requireNonNull(start, "window start is required");
        Objects.requireNonNull(end, "window end is required");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Window end must be after start: " + start + "-" + end);
        }
    }

    public Duration overlapWith(AttendanceInterval interval) {
        LocalTime overlapStart = interval.start().isAfter(start) ? interval.start() : start;
        LocalTime overlapEnd = interval.end().isBefore(end) ? interval.end() : end;
        return overlapEnd.isAfter(overlapStart) ? Duration.between(overlapStart, overlapEnd) : Duration.ZERO;
    }
}
