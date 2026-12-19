package com.localready.document;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.organization.SupplierExperience;

/**
 * What the rule engine needs about a supplier: its current documents (from this module)
 * and its years of experience (from the organization module).
 *
 * <p>Expired documents are included: the rule engine decides whether a document is still valid.
 * In the "dev" profile, com.localready.dev.DevData is used instead.
 */
@Component
@Profile("!dev")
class DocumentSupplierFacts implements SupplierFactsProvider {

    private final DocumentService documents;
    private final SupplierExperience experience;

    DocumentSupplierFacts(DocumentService documents, SupplierExperience experience) {
        this.documents = documents;
        this.experience = experience;
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierFacts factsOf(long supplierId) {
        List<DocumentSnapshot> current = documents.currentOf(supplierId).stream()
                .map(DocumentSupplierFacts::snapshotOf)
                .toList();
        return new SupplierFacts(current, experience.yearsOf(supplierId));
    }

    private static DocumentSnapshot snapshotOf(Document document) {
        return new DocumentSnapshot(document.id(), document.typeCode(), document.issueDate(),
                document.expiryDate(), document.sha256());
    }
}
