package com.localready.assessment;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.localready.document.port.EvaluatedDocuments;

/** Answers the document module from the stored document snapshots. Reads only. */
@Component
class AssessmentEvaluatedDocuments implements EvaluatedDocuments {

    private final AssessmentRepository assessments;

    AssessmentEvaluatedDocuments(AssessmentRepository assessments) {
        this.assessments = assessments;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean usedBy(long buyerOrganizationId, long supplierId, long documentId) {
        return assessments.existsWithDocument(buyerOrganizationId, supplierId, documentId);
    }
}
