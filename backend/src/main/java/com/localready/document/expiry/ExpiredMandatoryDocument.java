package com.localready.document.expiry;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.RuleType;

/**
 * Decides whether a qualified assessment must be suspended because a document expired (FR-11).
 *
 * <p>Only mandatory {@code DOCUMENT_VALID} criteria count, and only if a document of a listed type
 * has expired and no listed type is still valid today. The rule engine is not run again on purpose:
 * a mandatory manual criterion would come back as "pending review" and the reviewer's overrides
 * would be lost, so a supplier could be suspended although no document expired.
 * {@code minRemainingDays} is ignored here: it is checked when applying, but a qualification ends
 * only when the document really expires. A document is still valid on its expiry day.
 */
final class ExpiredMandatoryDocument {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ExpiredMandatoryDocument() {
    }

    /**
     * @param requirements criteria of the assessment's version
     * @param current      the supplier's current documents
     * @return the suspension reason, or empty if the assessment stays qualified
     */
    static Optional<String> reasonToSuspend(List<RequirementSpec> requirements, List<DocumentFact> current,
                                            LocalDate today) {
        for (RequirementSpec requirement : requirements) {
            if (!requirement.mandatory() || requirement.ruleType() != RuleType.DOCUMENT_VALID) {
                continue;
            }
            List<String> types = requirement.params().requireStringList("documentTypes");
            List<DocumentFact> listed = current.stream()
                    .filter(document -> types.contains(document.typeCode()))
                    .toList();
            boolean anyValid = listed.stream().anyMatch(document -> document.isValidFor(today, 0));
            Optional<DocumentFact> expired = listed.stream()
                    .filter(document -> !document.isValidFor(today, 0))
                    .findFirst();
            if (!anyValid && expired.isPresent()) {
                return Optional.of(reason(requirement, expired.get()));
            }
        }
        return Optional.empty();
    }

    private static String reason(RequirementSpec requirement, DocumentFact expired) {
        return "Mandatory document expired: " + expired.typeCode() + " on " + DATE.format(expired.expiryDate())
                + " (criterion: " + requirement.name() + ")";
    }
}
