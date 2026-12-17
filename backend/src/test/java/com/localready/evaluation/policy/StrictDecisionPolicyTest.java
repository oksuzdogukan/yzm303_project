package com.localready.evaluation.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.TestRequirement;

class StrictDecisionPolicyTest {

    private final DecisionPolicy policy = new StrictDecisionPolicy();

    @Test
    @DisplayName("every mandatory criterion MET is QUALIFIED")
    void allMandatoryMetIsQualified() {
        var decision = policy.decide(List.of(
                mandatory("Valid ISO 9001", RequirementResult.met("Valid: ISO_9001, expires 14/08/2027")),
                mandatory("At least 5 years of experience", RequirementResult.met("Profile states 8 years; at least 5 required"))));

        assertThat(decision.qualified()).isTrue();
        assertThat(decision.summary()).isEqualTo("QUALIFIED: all mandatory criteria met");
    }

    @Test
    @DisplayName("one mandatory criterion NOT_MET is NOT QUALIFIED, even if the others are MET")
    void oneMandatoryNotMetIsNotQualified() {
        var decision = policy.decide(List.of(
                mandatory("Valid ISO 9001", RequirementResult.met("Valid: ISO_9001, expires 14/08/2027")),
                mandatory("OHS certificate", RequirementResult.notMet("OHSAS_18001 expired on 12/10/2026", "Upload a valid ISO_45001 or OHSAS_18001 document"))));

        assertThat(decision.qualified()).isFalse();
        assertThat(decision.summary()).isEqualTo("NOT QUALIFIED: 1 mandatory criterion not met");
    }

    @Test
    @DisplayName("a MISSING mandatory criterion counts as not met")
    void missingMandatoryIsNotQualified() {
        var decision = policy.decide(List.of(
                mandatory("Valid ISO 9001", RequirementResult.missing("No document uploaded: ISO_9001", "Upload a valid ISO_9001 document"))));

        assertThat(decision.qualified()).isFalse();
        assertThat(decision.summary()).isEqualTo("NOT QUALIFIED: 1 mandatory criterion not met");
    }

    @Test
    @DisplayName("the summary counts NOT_MET and MISSING mandatory criteria together, in plural")
    void summaryCountsAllFailedMandatoryCriteria() {
        var decision = policy.decide(List.of(
                mandatory("Valid ISO 9001", RequirementResult.notMet("ISO_9001 expires on 22/12/2026, 10 days left; at least 30 required", null)),
                mandatory("At least 5 years of experience", RequirementResult.missing("Years of experience not stated in the profile", "Add your years of experience to your profile")),
                mandatory("OHS certificate", RequirementResult.met("Valid: ISO_45001, expires 12/12/2027"))));

        assertThat(decision.qualified()).isFalse();
        assertThat(decision.summary()).isEqualTo("NOT QUALIFIED: 2 mandatory criteria not met");
    }

    @Test
    @DisplayName("an optional criterion that is not met does not change the decision (A-12)")
    void optionalNotMetDoesNotChangeTheDecision() {
        var decision = policy.decide(List.of(
                mandatory("Valid ISO 9001", RequirementResult.met("Valid: ISO_9001, expires 14/08/2027")),
                optional("ISO 14001", RequirementResult.missing("No document uploaded: ISO_14001", "Upload a valid ISO_14001 document"))));

        assertThat(decision.qualified()).isTrue();
        assertThat(decision.summary()).isEqualTo("QUALIFIED: all mandatory criteria met");
    }

    @Test
    @DisplayName("a reviewer's override counts like an automatic result, in both directions")
    void reviewerOverrideChangesTheDecision() {
        var references = mandatory("At least 2 similar reference projects",
                RequirementResult.pendingReview("Awaiting reviewer: check the reference project documents"));

        var accepted = policy.decide(List.of(
                references.overriddenByReviewer(RequirementResult.met("2 similar projects verified"))));
        var rejected = policy.decide(List.of(
                references.overriddenByReviewer(RequirementResult.notMet("Only 1 similar project found", null))));

        assertThat(accepted.qualified()).isTrue();
        assertThat(rejected.qualified()).isFalse();
    }

    @Test
    @DisplayName("refuses to decide while a criterion is still PENDING_REVIEW")
    void pendingReviewIsRejected() {
        var results = List.of(
                mandatory("Valid ISO 9001", RequirementResult.met("Valid: ISO_9001, expires 14/08/2027")),
                optional("Reference projects", RequirementResult.pendingReview("Awaiting reviewer: check the reference project documents")));

        assertThatThrownBy(() -> policy.decide(results))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("'Reference projects'");
    }

    @Test
    @DisplayName("refuses to decide without any results, instead of a QUALIFIED with nothing checked")
    void emptyResultsAreRejected() {
        assertThatThrownBy(() -> policy.decide(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatNullPointerException().isThrownBy(() -> policy.decide(null));
    }

    private static CriterionResult mandatory(String name, RequirementResult result) {
        return row(name, true, result);
    }

    private static CriterionResult optional(String name, RequirementResult result) {
        return row(name, false, result);
    }

    /** The policy looks only at mandatory and status, so the rule type of these rows does not matter. */
    private static CriterionResult row(String name, boolean mandatory, RequirementResult result) {
        var requirement = new TestRequirement(1L, name, RuleType.MANUAL_CHECK, RuleParams.empty(), mandatory, 1);
        return CriterionResult.automatic(requirement, result);
    }
}
