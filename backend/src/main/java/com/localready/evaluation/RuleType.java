package com.localready.evaluation;

/**
 * Rule types the engine knows how to evaluate.
 *
 * <p>A criterion is stored as data: one of these types plus JSON parameters.
 * Adding a criterion is the buyer's job and needs no code change. Adding a new
 * type is the developer's job: one new Creator, one new Evaluator and one line
 * in {@code RuleCatalog}. Existing evaluators are not touched (Open/Closed).
 */
public enum RuleType {

    /** At least one of the listed document types is uploaded and valid for long enough. */
    DOCUMENT_VALID,

    /** The supplier has at least N years of experience. */
    MIN_EXPERIENCE_YEARS,

    /** A reviewer decides by hand, e.g. "are the reference projects similar?". */
    MANUAL_CHECK
}
