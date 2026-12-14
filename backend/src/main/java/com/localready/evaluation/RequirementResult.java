package com.localready.evaluation;

import java.util.Objects;

/**
 * Result of one criterion: a status and the reason behind it.
 *
 * <p>The constructor refuses a blank reason. This is the contract every
 * {@link RequirementEvaluator} must keep (Liskov Substitution): whichever evaluator
 * runs, the caller always gets an explainable result, never a bare "rejected".
 *
 * @param status         outcome of the check
 * @param reason         why, in words the supplier understands
 * @param requiredAction what the supplier should do next, or {@code null} if nothing
 */
public record RequirementResult(ResultStatus status, String reason, String requiredAction) {

    public RequirementResult {
        Objects.requireNonNull(status, "status");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Every result must carry a reason");
        }
        if (requiredAction != null && requiredAction.isBlank()) {
            requiredAction = null;
        }
    }

    public static RequirementResult met(String reason) {
        return new RequirementResult(ResultStatus.MET, reason, null);
    }

    public static RequirementResult notMet(String reason, String requiredAction) {
        return new RequirementResult(ResultStatus.NOT_MET, reason, requiredAction);
    }

    public static RequirementResult missing(String reason, String requiredAction) {
        return new RequirementResult(ResultStatus.MISSING, reason, requiredAction);
    }

    public static RequirementResult pendingReview(String reason) {
        return new RequirementResult(ResultStatus.PENDING_REVIEW, reason, null);
    }

    public boolean isMet() {
        return status == ResultStatus.MET;
    }
}
