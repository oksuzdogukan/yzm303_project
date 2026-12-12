package com.localready.evaluation;

import java.util.Objects;

/**
 * One row of the decision table: which criterion, how it was configured, and its result.
 *
 * <p>The decision policy works on a list of these. The assessment module stores them,
 * so the fields describing the criterion are copied here rather than referenced.
 */
public record CriterionResult(
        Long requirementId,
        String name,
        RuleType ruleType,
        boolean mandatory,
        int weight,
        RequirementResult result,
        ResultSource source) {

    public CriterionResult {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ruleType, "ruleType");
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(source, "source");
    }

    /** Result produced by the rule engine for {@code requirement}. */
    public static CriterionResult automatic(RequirementSpec requirement, RequirementResult result) {
        return new CriterionResult(requirement.id(), requirement.name(), requirement.ruleType(),
                requirement.mandatory(), requirement.weight(), result, ResultSource.AUTOMATIC);
    }

    /** Same criterion, with the reviewer's result replacing the current one. */
    public CriterionResult overriddenByReviewer(RequirementResult reviewerResult) {
        return new CriterionResult(requirementId, name, ruleType, mandatory, weight,
                reviewerResult, ResultSource.REVIEWER);
    }

    public ResultStatus status() {
        return result.status();
    }
}
