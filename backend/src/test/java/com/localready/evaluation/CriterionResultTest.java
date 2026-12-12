package com.localready.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CriterionResultTest {

    private final TestRequirement references = new TestRequirement(
            7L, "Referans projeler", RuleType.MANUAL_CHECK, RuleParams.empty(), false, 1);

    @Test
    void automaticResultCopiesTheCriterion() {
        var row = CriterionResult.automatic(references, RequirementResult.pendingReview("İnceleme bekliyor"));

        assertThat(row.requirementId()).isEqualTo(7L);
        assertThat(row.name()).isEqualTo("Referans projeler");
        assertThat(row.ruleType()).isEqualTo(RuleType.MANUAL_CHECK);
        assertThat(row.mandatory()).isFalse();
        assertThat(row.weight()).isEqualTo(1);
        assertThat(row.source()).isEqualTo(ResultSource.AUTOMATIC);
        assertThat(row.status()).isEqualTo(ResultStatus.PENDING_REVIEW);
    }

    @Test
    void reviewerOverrideKeepsTheCriterionAndChangesTheResult() {
        var automatic = CriterionResult.automatic(references, RequirementResult.pendingReview("İnceleme bekliyor"));

        var reviewed = automatic.overriddenByReviewer(RequirementResult.met("2 benzer proje doğrulandı"));

        assertThat(reviewed.name()).isEqualTo(automatic.name());
        assertThat(reviewed.status()).isEqualTo(ResultStatus.MET);
        assertThat(reviewed.source()).isEqualTo(ResultSource.REVIEWER);
        assertThat(automatic.status()).isEqualTo(ResultStatus.PENDING_REVIEW);
    }
}
