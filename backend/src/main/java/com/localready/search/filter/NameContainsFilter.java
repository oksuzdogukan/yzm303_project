package com.localready.search.filter;

import com.localready.search.SupplierCandidate;

/** Company name contains the given text. */
public record NameContainsFilter(String text) implements SupplierFilter {

    @Override
    public boolean matches(SupplierCandidate candidate) {
        return Text.normalize(candidate.profile().name()).contains(Text.normalize(text));
    }
}
