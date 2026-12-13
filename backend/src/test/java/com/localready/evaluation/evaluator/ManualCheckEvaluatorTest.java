package com.localready.evaluation.evaluator;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultStatus;

class ManualCheckEvaluatorTest {

    @Test
    @DisplayName("A manual criterion is always PENDING_REVIEW; the reason carries the reviewer's guidance")
    void alwaysWaitsForTheReviewer() {
        var evaluator = new ManualCheckEvaluator("At least 2 similar projects in the last 3 years");
        var ctx = EvaluationContext.builder(clockAt("2026-12-12")).experienceYears(20).build();

        RequirementResult result = evaluator.evaluate(ctx);

        assertThat(result.status()).isEqualTo(ResultStatus.PENDING_REVIEW);
        assertThat(result.reason()).isEqualTo("Awaiting reviewer: At least 2 similar projects in the last 3 years");
    }
}
