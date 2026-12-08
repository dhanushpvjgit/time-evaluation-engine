package com.timeeval.config;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** Aggregation periods. Weeks always run Monday to Sunday; months are calendar months. */
public enum PeriodType {

    WEEKLY {
        @Override
        public LocalDate startOf(LocalDate date) {
            return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }

        @Override
        public LocalDate endOf(LocalDate date) {
            return startOf(date).plusDays(6);
        }
    },

    MONTHLY {
        @Override
        public LocalDate startOf(LocalDate date) {
            return date.withDayOfMonth(1);
        }

        @Override
        public LocalDate endOf(LocalDate date) {
            return date.with(TemporalAdjusters.lastDayOfMonth());
        }
    };

    public abstract LocalDate startOf(LocalDate date);

    public abstract LocalDate endOf(LocalDate date);
}
