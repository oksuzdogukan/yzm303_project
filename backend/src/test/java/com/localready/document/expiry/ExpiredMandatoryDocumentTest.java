package com.localready.document.expiry;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;

class ExpiredMandatoryDocumentTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 1);

    record Requirement(Long id, String name, RuleType ruleType, RuleParams params, boolean mandatory, int weight)
            implements RequirementSpec {
    }

    private static Requirement documentValid(boolean mandatory, String... types) {
        RuleParams params = RuleParams.of(Map.of("documentTypes", List.of(types), "minRemainingDays", 30));
        return new Requirement(1L, "Quality certificate", RuleType.DOCUMENT_VALID, params, mandatory, 1);
    }

    private static DocumentFact document(String type, LocalDate expiry) {
        return new DocumentFact(1L, type, LocalDate.of(2024, 1, 1), expiry);
    }

    @Test
    void expiredMandatoryDocumentWithoutAlternativeSuspends() {
        List<DocumentFact> current = List.of(document("ISO_9001", TODAY.minusDays(1)));

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(List.of(documentValid(true, "ISO_9001")), current, TODAY))
                .contains("Mandatory document expired: ISO_9001 on 28/02/2027 (criterion: Quality certificate)");
    }

    @Test
    void validAlternativeKeepsTheQualification() {
        List<DocumentFact> current = List.of(
                document("OHSAS_18001", TODAY.minusDays(1)),
                document("ISO_45001", TODAY.plusYears(1)));

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(
                List.of(documentValid(true, "ISO_45001", "OHSAS_18001")), current, TODAY)).isEmpty();
    }

    @Test
    void documentIsStillValidOnItsExpiryDay() {
        List<DocumentFact> current = List.of(document("ISO_9001", TODAY));

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(List.of(documentValid(true, "ISO_9001")), current, TODAY))
                .isEmpty();
    }

    @Test
    void minRemainingDaysDoesNotSuspend() {
        List<DocumentFact> current = List.of(document("ISO_9001", TODAY.plusDays(5)));   // < 30 days, not expired

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(List.of(documentValid(true, "ISO_9001")), current, TODAY))
                .isEmpty();
    }

    @Test
    void optionalCriterionDoesNotSuspend() {
        List<DocumentFact> current = List.of(document("ISO_14001", TODAY.minusDays(1)));

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(List.of(documentValid(false, "ISO_14001")), current, TODAY))
                .isEmpty();
    }

    @Test
    void otherRuleTypesAreIgnored() {
        Requirement manual = new Requirement(2L, "Reference projects", RuleType.MANUAL_CHECK, RuleParams.empty(), true, 1);
        List<DocumentFact> current = List.of(document("ISO_9001", TODAY.minusDays(1)));

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(List.of(manual), current, TODAY)).isEmpty();
    }

    @Test
    void expiredDocumentOfAnUnlistedTypeDoesNotSuspend() {
        List<DocumentFact> current = List.of(
                document("ISO_9001", TODAY.plusYears(1)),
                document("TAX_CERTIFICATE", TODAY.minusDays(1)));

        assertThat(ExpiredMandatoryDocument.reasonToSuspend(List.of(documentValid(true, "ISO_9001")), current, TODAY))
                .isEmpty();
    }
}
