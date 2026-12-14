package com.localready.evaluation;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

/** A hand-built criterion for tests; in production the criteria module's entity plays this role. */
public record TestRequirement(Long id, String name, RuleType ruleType, RuleParams params,
                              boolean mandatory, int weight) implements RequirementSpec {

    public static TestRequirement of(RuleType type, Map<String, ?> params) {
        return new TestRequirement(1L, "Test criterion", type, RuleParams.of(params), true, 1);
    }

    /** A clock fixed at the start of {@code isoDate} (UTC), for deterministic "today". */
    public static Clock clockAt(String isoDate) {
        return Clock.fixed(LocalDate.parse(isoDate).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }
}
