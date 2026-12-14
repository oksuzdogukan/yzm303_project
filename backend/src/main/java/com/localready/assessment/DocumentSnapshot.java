package com.localready.assessment;

import java.time.LocalDate;
import java.util.Objects;

import com.localready.evaluation.DocumentFact;

import jakarta.persistence.Embeddable;

/**
 * A copy of one document's facts at the moment the assessment was evaluated.
 *
 * <p>The supplier may later upload a new version of the document. The assessment keeps
 * this copy, so an old decision is always shown with the documents it was based on (NFR-04).
 *
 * <p>Stored as rows of {@code assessment_document_snapshot} (a JPA embeddable).
 *
 * @param sha256 digest of the stored file, proves which file the decision used; may be {@code null}
 *               until the document module provides it
 */
@Embeddable
public record DocumentSnapshot(Long documentId, String typeCode, LocalDate issueDate, LocalDate expiryDate,
                               String sha256) {

    public DocumentSnapshot {
        Objects.requireNonNull(typeCode, "typeCode");
    }

    public static DocumentSnapshot of(DocumentFact fact, String sha256) {
        return new DocumentSnapshot(fact.documentId(), fact.typeCode(), fact.issueDate(), fact.expiryDate(), sha256);
    }

    /** Back to the rule engine's type, e.g. to re-run an old evaluation exactly. */
    public DocumentFact toFact() {
        return new DocumentFact(documentId, typeCode, issueDate, expiryDate);
    }
}
