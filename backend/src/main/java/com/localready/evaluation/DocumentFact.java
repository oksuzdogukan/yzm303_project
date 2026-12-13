package com.localready.evaluation;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * The facts about one uploaded document that the rule engine needs.
 *
 * <p>The assessment module builds these from the document module's data and stores
 * them as the assessment's snapshot, so a past decision can be shown unchanged
 * even after the supplier uploads new documents (NFR-04).
 *
 * @param documentId id in the document module
 * @param typeCode   document type code from the admin catalog, e.g. "ISO_9001"
 * @param issueDate  issue date, may be {@code null} if unknown
 * @param expiryDate expiry date, {@code null} for a document that does not expire
 */
public record DocumentFact(Long documentId, String typeCode, LocalDate issueDate, LocalDate expiryDate) {

    public DocumentFact {
        Objects.requireNonNull(typeCode, "typeCode");
    }

    public boolean expires() {
        return expiryDate != null;
    }

    /** Whole days from {@code today} until expiry; negative once expired. */
    public long remainingDays(LocalDate today) {
        if (expiryDate == null) {
            throw new IllegalStateException("Document " + typeCode + " does not expire");
        }
        return ChronoUnit.DAYS.between(today, expiryDate);
    }

    /**
     * Valid on {@code today} and still valid for at least {@code minRemainingDays} more days.
     * A document expiring today is valid today (0 days left).
     */
    public boolean isValidFor(LocalDate today, int minRemainingDays) {
        if (!expires()) {
            return true;
        }
        return remainingDays(today) >= Math.max(0, minRemainingDays);
    }
}
