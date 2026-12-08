package com.timeeval.calculation;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Duration;

/**
 * Strategy for computing one wage for one day.
 * The "type" field in the rule JSON selects the implementation; register new types here.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = AttendanceCalculation.class, name = "attendance"),
        @JsonSubTypes.Type(value = OvertimeCalculation.class, name = "overtime"),
        @JsonSubTypes.Type(value = OutsideWindowCalculation.class, name = "outsideWindow")
})
public interface DailyCalculation {

    Duration calculate(DayContext day);
}
