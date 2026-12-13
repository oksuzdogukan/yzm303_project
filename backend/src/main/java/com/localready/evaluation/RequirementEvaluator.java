package com.localready.evaluation;

/**
 * Product of the Factory Method pattern: checks one criterion against a supplier's data.
 *
 * <p>Contract for every implementation:
 * <ul>
 *   <li>Missing data is a result ({@link ResultStatus#MISSING}), not an exception.</li>
 *   <li>Every result carries a reason (enforced by {@link RequirementResult}).</li>
 *   <li>No database, network or clock access: everything comes from the context.</li>
 * </ul>
 */
public interface RequirementEvaluator {

    RequirementResult evaluate(EvaluationContext ctx);
}
