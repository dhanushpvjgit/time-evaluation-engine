package com.timeeval.model;

import java.time.Duration;
import java.time.LocalDate;

/** A named time duration for a date (from == to) or a period (e.g. a week or month). */
public record Wage(String name, LocalDate from, LocalDate to, Duration duration) {

    /** Duration as H:MM, e.g. "10:30". */
    public String formattedDuration() {
        return String.format("%d:%02d", duration.toHours(), duration.toMinutesPart());
    }
}
