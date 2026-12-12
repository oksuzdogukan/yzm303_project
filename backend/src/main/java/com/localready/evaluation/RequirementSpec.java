package com.localready.evaluation;

/**
 * What the rule engine needs to know about one criterion of a criteria set version.
 *
 * <p>The criteria module's {@code Requirement} entity implements this interface.
 * The dependency points from criteria to evaluation, never back, so the rule engine
 * stays plain Java with no knowledge of JPA or of how criteria are stored.
 */
public interface RequirementSpec {

    /** Database id, or {@code null} for a criterion that is not saved yet. */
    Long id();

    /** Name shown to users, e.g. "ISO 9001 geçerli olmalı". */
    String name();

    RuleType ruleType();

    RuleParams params();

    /** A mandatory criterion that is not met makes the supplier not qualified. */
    boolean mandatory();

    /** Relative importance used for the comparison score. */
    int weight();
}
