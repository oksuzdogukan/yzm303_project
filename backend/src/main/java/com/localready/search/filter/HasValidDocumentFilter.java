package com.localready.search.filter;

import java.time.LocalDate;

import com.localready.search.SupplierCandidate;

/**
 * Supplier has a document of this type that is valid today, e.g. "ISO_9001".
 * {@code today} comes from the injected clock, so tests are deterministic.
 */
public record HasValidDocumentFilter(String typeCode, LocalDate today) implements SupplierFilter {

    @Override
    public boolean matches(SupplierCandidate candidate) {
        return candidate.documents().stream()
                .anyMatch(d -> d.typeCode().equals(typeCode) && d.isValidFor(today, 0));
    }
}
