package com.localready.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RequirementResultTest {

    @Test
    void factoriesSetTheStatus() {
        assertThat(RequirementResult.met("Geçerli").status()).isEqualTo(ResultStatus.MET);
        assertThat(RequirementResult.notMet("Süresi dolmuş", "Yenileyin").status()).isEqualTo(ResultStatus.NOT_MET);
        assertThat(RequirementResult.missing("Yüklenmemiş", "Yükleyin").status()).isEqualTo(ResultStatus.MISSING);
        assertThat(RequirementResult.pendingReview("İnceleme bekliyor").status())
                .isEqualTo(ResultStatus.PENDING_REVIEW);
    }

    @Test
    void everyResultMustHaveAReason() {
        assertThatThrownBy(() -> RequirementResult.met(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RequirementResult.met("  ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statusIsRequired() {
        assertThatThrownBy(() -> new RequirementResult(null, "gerekçe", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void blankActionMeansNoAction() {
        assertThat(RequirementResult.notMet("Süresi dolmuş", " ").requiredAction()).isNull();
    }

    @Test
    void onlyMetIsMet() {
        assertThat(RequirementResult.met("Geçerli").isMet()).isTrue();
        assertThat(RequirementResult.pendingReview("İnceleme bekliyor").isMet()).isFalse();
    }
}
