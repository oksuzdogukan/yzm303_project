package com.localready.assessment.port;

import java.util.List;

import com.localready.assessment.DocumentSnapshot;

/**
 * What the assessment module needs to know about a supplier at evaluation time.
 * Implemented by the document / organization modules.
 */
public interface SupplierFactsProvider {

    SupplierFacts factsOf(long supplierId);

    /**
     * @param documents       the supplier's current documents, with file digests (become the snapshot)
     * @param experienceYears from the profile, {@code null} if not stated
     */
    record SupplierFacts(List<DocumentSnapshot> documents, Integer experienceYears) {

        public SupplierFacts {
            documents = List.copyOf(documents);
        }
    }
}
