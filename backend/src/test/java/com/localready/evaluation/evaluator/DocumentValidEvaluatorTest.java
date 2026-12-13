package com.localready.evaluation.evaluator;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultStatus;

class DocumentValidEvaluatorTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-12");

    private static DocumentFact doc(String type, LocalDate expiry) {
        return new DocumentFact(null, type, null, expiry);
    }

    private static EvaluationContext contextWith(DocumentFact... documents) {
        return EvaluationContext.builder(clockAt("2026-12-12")).documents(List.of(documents)).build();
    }

    private static final DocumentValidEvaluator ISO_9001_30_DAYS =
            new DocumentValidEvaluator(List.of("ISO_9001"), 30);

    private static final DocumentValidEvaluator HEALTH_AND_SAFETY =
            new DocumentValidEvaluator(List.of("ISO_45001", "OHSAS_18001"), 0);

    @Test
    @DisplayName("TC-01: valid ISO 9001 with 90 days left is MET; the reason names the document and its expiry")
    void validDocumentIsMetWithItsExpiry() {
        RequirementResult result = ISO_9001_30_DAYS.evaluate(contextWith(doc("ISO_9001", TODAY.plusDays(90))));

        assertThat(result.status()).isEqualTo(ResultStatus.MET);
        assertThat(result.reason()).isEqualTo("Valid: ISO_9001, expires 2027-03-12");
        assertThat(result.requiredAction()).isNull();
    }

    @Test
    @DisplayName("TC-02 (boundary): minRemainingDays = 30 with 29 days left is NOT_MET")
    void oneDayShortOfTheMinimumIsNotMet() {
        RequirementResult result = ISO_9001_30_DAYS.evaluate(contextWith(doc("ISO_9001", TODAY.plusDays(29))));

        assertThat(result.status()).isEqualTo(ResultStatus.NOT_MET);
        assertThat(result.reason())
                .isEqualTo("ISO_9001 expires on 2027-01-10, 29 days left; at least 30 required");
        assertThat(result.requiredAction())
                .isEqualTo("Upload a valid ISO_9001 document with at least 30 days until expiry");
    }

    @Test
    @DisplayName("Boundary: exactly 30 days left is MET")
    void exactlyTheMinimumIsMet() {
        RequirementResult result = ISO_9001_30_DAYS.evaluate(contextWith(doc("ISO_9001", TODAY.plusDays(30))));

        assertThat(result.status()).isEqualTo(ResultStatus.MET);
    }

    @Test
    @DisplayName("TC-03 (error): required document never uploaded is MISSING, no exception")
    void noDocumentIsMissingNotAnException() {
        RequirementResult result = HEALTH_AND_SAFETY.evaluate(contextWith(doc("ISO_9001", TODAY.plusDays(400))));

        assertThat(result.status()).isEqualTo(ResultStatus.MISSING);
        assertThat(result.reason()).isEqualTo("No document uploaded: ISO_45001 or OHSAS_18001");
        assertThat(result.requiredAction()).isEqualTo("Upload a valid ISO_45001 or OHSAS_18001 document");
    }

    @Test
    @DisplayName("TC-04: alternative documents, no ISO 45001 but a valid OHSAS 18001, is MET")
    void anyAlternativeDocumentIsEnough() {
        RequirementResult result = HEALTH_AND_SAFETY.evaluate(contextWith(doc("OHSAS_18001", TODAY.plusDays(10))));

        assertThat(result.status()).isEqualTo(ResultStatus.MET);
        assertThat(result.reason()).isEqualTo("Valid: OHSAS_18001, expires 2026-12-22");
    }

    @Test
    @DisplayName("Guide §3.2: no ISO 45001 and an expired OHSAS 18001 is NOT_MET, with a reason per type")
    void expiredAlternativeIsNotMetWithAReasonPerType() {
        RequirementResult result = HEALTH_AND_SAFETY.evaluate(
                contextWith(doc("OHSAS_18001", LocalDate.parse("2026-10-01"))));

        assertThat(result.status()).isEqualTo(ResultStatus.NOT_MET);
        assertThat(result.reason()).isEqualTo("ISO_45001 not uploaded; OHSAS_18001 expired on 2026-10-01");
        assertThat(result.requiredAction()).isEqualTo("Upload a valid ISO_45001 or OHSAS_18001 document");
    }

    @Test
    @DisplayName("Several documents of one type: the latest-expiring one is reported")
    void reportsTheLatestDocumentOfEachType() {
        RequirementResult result = ISO_9001_30_DAYS.evaluate(contextWith(
                doc("ISO_9001", LocalDate.parse("2025-05-01")),
                doc("ISO_9001", TODAY.minusDays(1))));

        assertThat(result.reason()).isEqualTo("ISO_9001 expired on 2026-12-11");
    }

    @Test
    @DisplayName("A document without an expiry date is always valid: MET")
    void documentWithoutExpiryIsMet() {
        RequirementResult result = ISO_9001_30_DAYS.evaluate(contextWith(doc("ISO_9001", null)));

        assertThat(result.status()).isEqualTo(ResultStatus.MET);
        assertThat(result.reason()).isEqualTo("Valid: ISO_9001, no expiry date");
    }
}
