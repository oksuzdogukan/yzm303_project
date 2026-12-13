package com.localready.assessment;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultSource;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleType;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One row of an assessment's decision table.
 *
 * <p>Keeps the rule engine's automatic result and, separately, the reviewer's override.
 * The automatic result is never thrown away, so the decision screen and the audit can
 * show "the system said X, reviewer A changed it to Y because ...".
 *
 * <p>The criterion's name, type, mandatory flag and weight are copied here, not referenced:
 * if the buyer publishes a new criteria version, this old row still shows what was assessed.
 * {@link CriterionResult} belongs to the rule engine and has no JPA annotations, so its
 * fields are stored as columns and the record is rebuilt when read.
 */
@Entity
@Table(name = "assessment_criterion")
public class AssessmentCriterion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // copy of the criterion
    private Long requirementId;
    private String name;
    @Enumerated(EnumType.STRING)
    private RuleType ruleType;
    private boolean mandatory;
    private int weight;

    // automatic result from the rule engine
    @Enumerated(EnumType.STRING)
    private ResultStatus autoStatus;
    private String autoReason;
    private String autoRequiredAction;

    // reviewer override, all null until a reviewer overrides
    @Enumerated(EnumType.STRING)
    private ResultStatus overrideStatus;
    private String overrideReason;
    private String overrideRequiredAction;
    private Long overriddenBy;
    private Instant overriddenAt;

    /** For JPA only. */
    protected AssessmentCriterion() {
    }

    AssessmentCriterion(CriterionResult automatic) {
        Objects.requireNonNull(automatic, "automatic");
        this.requirementId = automatic.requirementId();
        this.name = automatic.name();
        this.ruleType = automatic.ruleType();
        this.mandatory = automatic.mandatory();
        this.weight = automatic.weight();
        this.autoStatus = automatic.status();
        this.autoReason = automatic.result().reason();
        this.autoRequiredAction = automatic.result().requiredAction();
    }

    /** Package-private: only {@link Assessment} may change a row, and only while it is IN_REVIEW. */
    void override(RequirementResult reviewerResult, long reviewerId, Instant at) {
        Objects.requireNonNull(reviewerResult, "reviewerResult");
        Objects.requireNonNull(at, "at");
        if (reviewerResult.status() == ResultStatus.PENDING_REVIEW) {
            throw new IllegalArgumentException("A reviewer must decide MET, NOT_MET or MISSING, not PENDING_REVIEW");
        }
        this.overrideStatus = reviewerResult.status();
        this.overrideReason = reviewerResult.reason();
        this.overrideRequiredAction = reviewerResult.requiredAction();
        this.overriddenBy = reviewerId;
        this.overriddenAt = at;
    }

    public Long id() {
        return id;
    }

    public Long requirementId() {
        return requirementId;
    }

    /** The result that counts: the reviewer's if there is one, otherwise the automatic one. */
    public CriterionResult effective() {
        if (!isOverridden()) {
            return automatic();
        }
        var reviewer = new RequirementResult(overrideStatus, overrideReason, overrideRequiredAction);
        return new CriterionResult(requirementId, name, ruleType, mandatory, weight, reviewer, ResultSource.REVIEWER);
    }

    public CriterionResult automatic() {
        var result = new RequirementResult(autoStatus, autoReason, autoRequiredAction);
        return new CriterionResult(requirementId, name, ruleType, mandatory, weight, result, ResultSource.AUTOMATIC);
    }

    public boolean isOverridden() {
        return overrideStatus != null;
    }

    public ResultSource source() {
        return isOverridden() ? ResultSource.REVIEWER : ResultSource.AUTOMATIC;
    }

    public Optional<Long> overriddenBy() {
        return Optional.ofNullable(overriddenBy);
    }

    public Optional<Instant> overriddenAt() {
        return Optional.ofNullable(overriddenAt);
    }
}
