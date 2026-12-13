package com.localready.evaluation.evaluator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RequirementResult;

/**
 * ConcreteProduct for {@code DOCUMENT_VALID}: the supplier has a valid document of one of the
 * listed types, still valid for at least {@code minRemainingDays} days.
 *
 * <ul>
 *   <li>MET: a qualifying document exists; the reason names it and its expiry.</li>
 *   <li>NOT_MET: documents of these types exist but none qualifies; the reason says why for each type.</li>
 *   <li>MISSING: no document of these types was uploaded. A result, not an exception (LSP).</li>
 * </ul>
 *
 * <p>Dates in reasons use ISO format (yyyy-MM-dd), which reads the same in every locale.
 */
public final class DocumentValidEvaluator implements RequirementEvaluator {

    private final List<String> documentTypes;
    private final int minRemainingDays;

    /** Built by {@code DocumentValidCreator}, which has already validated the parameters. */
    public DocumentValidEvaluator(List<String> documentTypes, int minRemainingDays) {
        this.documentTypes = documentTypes.stream().map(Objects::requireNonNull).distinct().toList();
        this.minRemainingDays = minRemainingDays;
    }

    @Override
    public RequirementResult evaluate(EvaluationContext ctx) {
        Optional<DocumentFact> valid = ctx.findValidDocument(documentTypes, minRemainingDays);
        if (valid.isPresent()) {
            DocumentFact document = valid.get();
            String expiry = document.expires() ? "expires " + document.expiryDate() : "no expiry date";
            return RequirementResult.met("Valid: " + document.typeCode() + ", " + expiry);
        }
        if (ctx.hasAnyDocument(documentTypes)) {
            return RequirementResult.notMet(whyNoneQualifies(ctx), requiredAction());
        }
        return RequirementResult.missing("No document uploaded: " + typesText(), requiredAction());
    }

    /** One part per listed type, e.g. "ISO_45001 not uploaded; OHSAS_18001 expired on 2026-10-01". */
    private String whyNoneQualifies(EvaluationContext ctx) {
        List<String> parts = new ArrayList<>();
        for (String type : documentTypes) {
            // None of them is valid, so every one has an expiry date; report the latest.
            Optional<DocumentFact> latest = ctx.documentsOf(List.of(type)).stream()
                    .filter(DocumentFact::expires)
                    .max(Comparator.comparing(DocumentFact::expiryDate));
            parts.add(latest.map(document -> describe(document, ctx.today())).orElse(type + " not uploaded"));
        }
        return String.join("; ", parts);
    }

    private String describe(DocumentFact document, LocalDate today) {
        long remaining = document.remainingDays(today);
        if (remaining < 0) {
            return document.typeCode() + " expired on " + document.expiryDate();
        }
        return document.typeCode() + " expires on " + document.expiryDate() + ", " + remaining
                + " days left; at least " + minRemainingDays + " required";
    }

    private String requiredAction() {
        String action = "Upload a valid " + typesText() + " document";
        return minRemainingDays > 0
                ? action + " with at least " + minRemainingDays + " days until expiry"
                : action;
    }

    private String typesText() {
        return String.join(" or ", documentTypes);
    }
}
