package com.localready.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RequirementResultTest {

    @Test
    void factoriesSetTheStatus() {
        assertThat(RequirementResult.met("Valid").status()).isEqualTo(ResultStatus.MET);
        assertThat(RequirementResult.notMet("Expired", "Renew it").status()).isEqualTo(ResultStatus.NOT_MET);
        assertThat(RequirementResult.missing("Not uploaded", "Upload it").status()).isEqualTo(ResultStatus.MISSING);
        assertThat(RequirementResult.pendingReview("Awaiting review").status())
                .isEqualTo(ResultStatus.PENDING_REVIEW);
    }

    @Test
    void everyResultMustHaveAReason() {
        assertThatThrownBy(() -> RequirementResult.met(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RequirementResult.met("  ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statusIsRequired() {
        assertThatThrownBy(() -> new RequirementResult(null, "reason", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void blankActionMeansNoAction() {
        assertThat(RequirementResult.notMet("Expired", " ").requiredAction()).isNull();
    }

    @Test
    void onlyMetIsMet() {
        assertThat(RequirementResult.met("Valid").isMet()).isTrue();
        assertThat(RequirementResult.pendingReview("Awaiting review").isMet()).isFalse();
    }
}
