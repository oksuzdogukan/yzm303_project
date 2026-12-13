package com.localready.evaluation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Everything an evaluator may know about the supplier being assessed, frozen at one moment.
 *
 * <p>Evaluators read only from here and never touch the database or the system clock.
 * That keeps them pure: a unit test builds a context by hand with {@code Clock.fixed(...)}
 * and gets the same answer every time (NFR-06).
 */
public final class EvaluationContext {

    private final LocalDate today;
    private final List<DocumentFact> documents;
    private final Integer experienceYears;

    private EvaluationContext(Builder builder) {
        this.today = builder.today;
        this.documents = List.copyOf(builder.documents);
        this.experienceYears = builder.experienceYears;
    }

    /** "Today" comes from the injected clock, never from {@code LocalDate.now()}. */
    public static Builder builder(Clock clock) {
        return new Builder(LocalDate.now(Objects.requireNonNull(clock, "clock")));
    }

    public LocalDate today() {
        return today;
    }

    /** All documents of the supplier. Unmodifiable. */
    public List<DocumentFact> documents() {
        return documents;
    }

    /** Empty when the profile does not state the experience. */
    public OptionalInt experienceYears() {
        return experienceYears == null ? OptionalInt.empty() : OptionalInt.of(experienceYears);
    }

    /** Documents whose type is one of {@code typeCodes}, valid or not. */
    public List<DocumentFact> documentsOf(Collection<String> typeCodes) {
        return documents.stream()
                .filter(document -> typeCodes.contains(document.typeCode()))
                .toList();
    }

    public boolean hasAnyDocument(Collection<String> typeCodes) {
        return !documentsOf(typeCodes).isEmpty();
    }

    /**
     * A document of any of the given types (alternatives, e.g. ISO 45001 or OHSAS 18001)
     * that is valid for at least {@code minRemainingDays}. If several qualify, the one
     * that stays valid longest is returned; a document without expiry beats all.
     */
    public Optional<DocumentFact> findValidDocument(Collection<String> typeCodes, int minRemainingDays) {
        return documentsOf(typeCodes).stream()
                .filter(document -> document.isValidFor(today, minRemainingDays))
                .max(Comparator.comparing(DocumentFact::expiryDate,
                        Comparator.nullsLast(Comparator.naturalOrder())));
    }

    public static final class Builder {

        private final LocalDate today;
        private final List<DocumentFact> documents = new ArrayList<>();
        private Integer experienceYears;

        private Builder(LocalDate today) {
            this.today = today;
        }

        public Builder document(DocumentFact document) {
            documents.add(Objects.requireNonNull(document, "document"));
            return this;
        }

        public Builder documents(Collection<DocumentFact> documents) {
            documents.forEach(this::document);
            return this;
        }

        public Builder experienceYears(Integer years) {
            this.experienceYears = years;
            return this;
        }

        public EvaluationContext build() {
            return new EvaluationContext(this);
        }
    }
}
