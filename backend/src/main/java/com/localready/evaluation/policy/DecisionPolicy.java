package com.localready.evaluation.policy;

import java.util.List;

import com.localready.evaluation.CriterionResult;

/**
 * Turns the per-criterion results of an assessment into a final decision.
 *
 * <p>The first implementation is StrictDecisionPolicy (all mandatory criteria MET means qualified).
 * A weighted-score policy can be added later as a new class without touching callers (OCP).
 *
 * <p>Contract: the input never contains PENDING_REVIEW results; the assessment refuses to
 * decide while a manual criterion is still waiting for the reviewer.
 */
public interface DecisionPolicy {

    Decision decide(List<CriterionResult> results);
}
