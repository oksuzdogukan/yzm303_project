package com.localready.search.filter;

import java.util.Set;

import com.localready.assessment.AssessmentStatus;
import com.localready.search.SupplierCandidate;

/** The supplier's latest assessment at the searching buyer is in one of these statuses, e.g. QUALIFIED. */
public record QualificationStatusFilter(Set<AssessmentStatus> statuses) implements SupplierFilter {

    public QualificationStatusFilter {
        statuses = Set.copyOf(statuses);
    }

    @Override
    public boolean matches(SupplierCandidate candidate) {
        return candidate.statusForBuyer().map(statuses::contains).orElse(false);
    }
}
