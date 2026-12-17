package com.localready.evaluation.policy;

import java.util.List;
import java.util.Objects;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.ResultStatus;

/**
 * The decision rule of the project guide (section 3.2): a supplier is QUALIFIED only if every
 * mandatory criterion is MET.
 *
 * <ul>
 *   <li>A mandatory criterion that is NOT_MET or MISSING makes the supplier NOT QUALIFIED;
 *       there is no conditional approval (assumption A-11).</li>
 *   <li>Optional criteria never change the decision; they only lower the comparison score (A-12).</li>
 *   <li>Only each criterion's current result counts, so a reviewer's override weighs exactly
 *       like an automatic result.</li>
 * </ul>
 *
 * <p>Stateless, so one instance can serve every request.
 */
public final class StrictDecisionPolicy implements DecisionPolicy {

    @Override
    public Decision decide(List<CriterionResult> results) {
        Objects.requireNonNull(results, "results");
        if (results.isEmpty()) {
            throw new IllegalArgumentException("Cannot decide without any criterion results");
        }
        for (CriterionResult result : results) {
            if (result.status() == ResultStatus.PENDING_REVIEW) {
                throw new IllegalArgumentException(
                        "Cannot decide while '" + result.name() + "' is waiting for a reviewer");
            }
        }

        long mandatoryNotMet = results.stream()
                .filter(CriterionResult::mandatory)
                .filter(result -> result.status() != ResultStatus.MET)
                .count();

        if (mandatoryNotMet == 0) {
            return new Decision(true, "QUALIFIED: all mandatory criteria met");
        }
        return new Decision(false, "NOT QUALIFIED: " + mandatoryNotMet + " mandatory "
                + (mandatoryNotMet == 1 ? "criterion" : "criteria") + " not met");
    }
}
