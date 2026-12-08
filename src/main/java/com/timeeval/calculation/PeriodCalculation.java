package com.timeeval.calculation;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Duration;
import java.util.Set;

/**
 * Strategy for computing one wage for a whole period from already computed daily wages.
 * The "type" field in the rule JSON selects the implementation; register new types here.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = SumCalculation.class, name = "sum"),
        @JsonSubTypes.Type(value = ThresholdExcessCalculation.class, name = "excessOverThreshold")
})
public interface PeriodCalculation {

    Duration calculate(PeriodContext period);

    /** Names of the daily wages this calculation reads, used to validate the configuration up front. */
    Set<String> referencedDailyWages();
}
