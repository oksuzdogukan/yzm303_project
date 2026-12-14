package com.localready.evaluation;

import static com.localready.evaluation.TestRequirement.clockAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class EvaluationContextTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-12");

    private static DocumentFact doc(String type, LocalDate expiry) {
        return new DocumentFact(null, type, null, expiry);
    }

    private static EvaluationContext contextWith(DocumentFact... documents) {
        return EvaluationContext.builder(clockAt("2026-12-12")).documents(List.of(documents)).build();
    }

    @Test
    void todayComesFromTheClock() {
        assertThat(EvaluationContext.builder(clockAt("2026-12-12")).build().today()).isEqualTo(TODAY);
    }

    @Test
    void exactlyTheMinimumDaysLeftIsValid() {
        var ctx = contextWith(doc("ISO_9001", TODAY.plusDays(30)));

        assertThat(ctx.findValidDocument(List.of("ISO_9001"), 30)).isPresent();
    }

    @Test
    void oneDayShortOfTheMinimumIsNotValid() {
        var ctx = contextWith(doc("ISO_9001", TODAY.plusDays(29)));

        assertThat(ctx.findValidDocument(List.of("ISO_9001"), 30)).isEmpty();
    }

    @Test
    void documentExpiringTodayIsStillValidToday() {
        var ctx = contextWith(doc("ISO_45001", TODAY));

        assertThat(ctx.findValidDocument(List.of("ISO_45001"), 0)).isPresent();
    }

    @Test
    void expiredDocumentIsNotValid() {
        var ctx = contextWith(doc("OHSAS_18001", LocalDate.parse("2026-10-01")));

        assertThat(ctx.findValidDocument(List.of("OHSAS_18001"), 0)).isEmpty();
        assertThat(ctx.hasAnyDocument(List.of("OHSAS_18001"))).isTrue();
    }

    @Test
    void anyAlternativeTypeCountsAndTheLongestValidWins() {
        DocumentFact ohsas = doc("OHSAS_18001", TODAY.plusDays(100));
        DocumentFact iso = doc("ISO_45001", TODAY.plusDays(400));
        var ctx = contextWith(ohsas, iso);

        assertThat(ctx.findValidDocument(List.of("ISO_45001", "OHSAS_18001"), 0)).contains(iso);
    }

    @Test
    void documentWithoutExpiryIsAlwaysValid() {
        DocumentFact registry = doc("TRADE_REGISTRY", null);
        var ctx = contextWith(doc("TRADE_REGISTRY", TODAY.plusDays(10)), registry);

        assertThat(ctx.findValidDocument(List.of("TRADE_REGISTRY"), 365)).contains(registry);
    }

    @Test
    void otherTypesAreIgnored() {
        var ctx = contextWith(doc("ISO_14001", TODAY.plusDays(400)));

        assertThat(ctx.documentsOf(List.of("ISO_9001"))).isEmpty();
        assertThat(ctx.hasAnyDocument(List.of("ISO_9001"))).isFalse();
    }

    @Test
    void experienceIsEmptyUnlessGiven() {
        assertThat(EvaluationContext.builder(clockAt("2026-12-12")).build().experienceYears()).isEmpty();
        assertThat(EvaluationContext.builder(clockAt("2026-12-12")).experienceYears(8).build().experienceYears())
                .hasValue(8);
    }

    @Test
    void documentListCannotBeChanged() {
        var ctx = contextWith(doc("ISO_9001", TODAY));

        assertThatThrownBy(() -> ctx.documents().clear()).isInstanceOf(UnsupportedOperationException.class);
    }
}
