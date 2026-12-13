package com.localready.assessment;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultSource;
import com.localready.evaluation.ResultStatus;

/**
 * One row of an assessment's decision table.
 *
 * <p>Keeps the rule engine's automatic result and, separately, the reviewer's override.
 * The automatic result is never thrown away, so the decision screen and the audit can
 * show "the system said X, reviewer A changed it to Y because ...".
 */
public final class AssessmentCriterion {

    private final CriterionResult automatic;
    private CriterionResult override;      // null until a reviewer overrides
    private Long overriddenBy;
    private Instant overriddenAt;

    AssessmentCriterion(CriterionResult automatic) {
        this.automatic = Objects.requireNonNull(automatic, "automatic");
    }

    /** Package-private: only {@link Assessment} may change a row, and only while it is IN_REVIEW. */
    void override(RequirementResult reviewerResult, long reviewerId, Instant at) {
        Objects.requireNonNull(reviewerResult, "reviewerResult");
        Objects.requireNonNull(at, "at");
        if (reviewerResult.status() == ResultStatus.PENDING_REVIEW) {
            throw new IllegalArgumentException("A reviewer must decide MET, NOT_MET or MISSING, not PENDING_REVIEW");
        }
        this.override = automatic.overriddenByReviewer(reviewerResult);
        this.overriddenBy = reviewerId;
        this.overriddenAt = at;
    }

    public Long requirementId() {
        return automatic.requirementId();
    }

    /** The result that counts: the reviewer's if there is one, otherwise the automatic one. */
    public CriterionResult effective() {
        return override != null ? override : automatic;
    }

    public CriterionResult automatic() {
        return automatic;
    }

    public boolean isOverridden() {
        return override != null;
    }

    public ResultSource source() {
        return effective().source();
    }

    public Optional<Long> overriddenBy() {
        return Optional.ofNullable(overriddenBy);
    }

    public Optional<Instant> overriddenAt() {
        return Optional.ofNullable(overriddenAt);
    }
}
