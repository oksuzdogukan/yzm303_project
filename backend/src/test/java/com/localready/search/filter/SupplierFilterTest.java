package com.localready.search.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.localready.assessment.AssessmentStatus;
import com.localready.evaluation.DocumentFact;
import com.localready.search.SupplierCandidate;
import com.localready.search.port.SupplierDirectory.SupplierProfile;

class SupplierFilterTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 13);

    private final SupplierCandidate kaynakci = candidate(
            new SupplierProfile(1L, "Yıldız Kaynak Atölyesi", "Kaynak İşleri", "İSTANBUL"),
            Optional.of(AssessmentStatus.QUALIFIED),
            List.of(new DocumentFact(5L, "ISO_9001", null, LocalDate.of(2027, 8, 14)),
                    new DocumentFact(6L, "OHSAS_18001", null, LocalDate.of(2026, 10, 1))));

    @Test
    void textComparisonIgnoresTurkishCaseAndLetters() {
        assertThat(new CityFilter("istanbul").matches(kaynakci)).isTrue();
        assertThat(new CityFilter("Istanbul").matches(kaynakci)).isTrue();
        assertThat(new SectorFilter("kaynak isleri").matches(kaynakci)).isTrue();
        assertThat(new NameContainsFilter("YILDIZ").matches(kaynakci)).isTrue();
        assertThat(new CityFilter("Kocaeli").matches(kaynakci)).isFalse();
    }

    @Test
    void missingProfileFieldNeverMatches() {
        SupplierCandidate noCity = candidate(new SupplierProfile(2L, "X", null, null), Optional.empty(), List.of());

        assertThat(new CityFilter("İstanbul").matches(noCity)).isFalse();
        assertThat(new SectorFilter("Kaynak").matches(noCity)).isFalse();
    }

    @Test
    void documentMustBeOfTheTypeAndValidToday() {
        assertThat(new HasValidDocumentFilter("ISO_9001", TODAY).matches(kaynakci)).isTrue();
        assertThat(new HasValidDocumentFilter("OHSAS_18001", TODAY).matches(kaynakci)).isFalse();   // expired
        assertThat(new HasValidDocumentFilter("ISO_14001", TODAY).matches(kaynakci)).isFalse();     // none
    }

    @Test
    void documentExpiringTodayIsStillValid() {
        SupplierCandidate lastDay = candidate(new SupplierProfile(3L, "Y", null, null), Optional.empty(),
                List.of(new DocumentFact(7L, "ISO_9001", null, TODAY)));

        assertThat(new HasValidDocumentFilter("ISO_9001", TODAY).matches(lastDay)).isTrue();
    }

    @Test
    void statusFilterNeedsAnAssessmentAtThisBuyer() {
        SupplierCandidate neverApplied = candidate(new SupplierProfile(4L, "Z", null, null), Optional.empty(), List.of());
        var qualifiedOrSuspended = new QualificationStatusFilter(Set.of(AssessmentStatus.QUALIFIED, AssessmentStatus.SUSPENDED));

        assertThat(qualifiedOrSuspended.matches(kaynakci)).isTrue();
        assertThat(qualifiedOrSuspended.matches(neverApplied)).isFalse();
    }

    private static SupplierCandidate candidate(SupplierProfile profile, Optional<AssessmentStatus> status,
                                               List<DocumentFact> documents) {
        return new SupplierCandidate(profile, status, () -> documents);
    }
}
