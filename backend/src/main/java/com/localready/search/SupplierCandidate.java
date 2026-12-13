package com.localready.search;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import com.localready.assessment.AssessmentStatus;
import com.localready.evaluation.DocumentFact;
import com.localready.search.port.SupplierDirectory.SupplierProfile;

/**
 * One supplier as the search filters see it.
 *
 * <p>Documents are loaded only when a filter asks for them, and at most once: a search by
 * sector alone never calls the document module.
 *
 * @param statusForBuyer status of the supplier's latest assessment at the searching buyer company
 */
public final class SupplierCandidate {

    private final SupplierProfile profile;
    private final Optional<AssessmentStatus> statusForBuyer;
    private final Supplier<List<DocumentFact>> documentLoader;
    private List<DocumentFact> documents;      // null until first asked

    public SupplierCandidate(SupplierProfile profile, Optional<AssessmentStatus> statusForBuyer,
                             Supplier<List<DocumentFact>> documentLoader) {
        this.profile = profile;
        this.statusForBuyer = statusForBuyer;
        this.documentLoader = documentLoader;
    }

    public SupplierProfile profile() {
        return profile;
    }

    public Optional<AssessmentStatus> statusForBuyer() {
        return statusForBuyer;
    }

    public List<DocumentFact> documents() {
        if (documents == null) {
            documents = List.copyOf(documentLoader.get());
        }
        return documents;
    }
}
