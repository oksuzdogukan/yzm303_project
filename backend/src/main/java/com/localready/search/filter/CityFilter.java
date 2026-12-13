package com.localready.search.filter;

import com.localready.search.SupplierCandidate;

/** Supplier is located in the given city. */
public record CityFilter(String city) implements SupplierFilter {

    @Override
    public boolean matches(SupplierCandidate candidate) {
        return Text.normalize(candidate.profile().city()).equals(Text.normalize(city));
    }
}
