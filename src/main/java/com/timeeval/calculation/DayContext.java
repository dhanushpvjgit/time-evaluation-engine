package com.timeeval.calculation;

import com.timeeval.model.AttendanceInterval;
import com.timeeval.model.DayInfo;
import com.timeeval.model.TimeWindow;

import java.time.Duration;
import java.util.List;

public record DayContext(DayInfo info, List<AttendanceInterval> intervals) {

    public DayContext {
        intervals = List.copyOf(intervals);
    }

    public Duration attendance() {
        return intervals.stream().map(AttendanceInterval::duration).reduce(Duration.ZERO, Duration::plus);
    }

    public Duration attendanceWithin(TimeWindow window) {
        return intervals.stream().map(window::overlapWith).reduce(Duration.ZERO, Duration::plus);
    }
}
