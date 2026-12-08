package com.timeeval.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The complete rule set, grouped by evaluation level. Map keys are the produced wage names.
 * Period rules may only reference daily wage names; this is checked on construction.
 */
public record RuleConfiguration(Map<String, DailyRule> daily,
                                Map<String, PeriodRule> weekly,
                                Map<String, PeriodRule> monthly) {

    public RuleConfiguration {
        daily = orderedCopy(daily);
        weekly = orderedCopy(weekly);
        monthly = orderedCopy(monthly);
        requireKnownSources(daily, weekly, "weekly");
        requireKnownSources(daily, monthly, "monthly");
    }

    public Map<String, PeriodRule> rulesFor(PeriodType period) {
        return switch (period) {
            case WEEKLY -> weekly;
            case MONTHLY -> monthly;
        };
    }

    private static <T> Map<String, T> orderedCopy(Map<String, T> rules) {
        return rules == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(rules));
    }

    private static void requireKnownSources(Map<String, DailyRule> daily, Map<String, PeriodRule> periodRules, String level) {
        periodRules.forEach((wageName, rule) -> {
            for (String source : rule.calculation().referencedDailyWages()) {
                if (!daily.containsKey(source)) {
                    throw new IllegalArgumentException(
                            level + " rule '" + wageName + "' references unknown daily wage '" + source + "'");
                }
            }
        });
    }
}
