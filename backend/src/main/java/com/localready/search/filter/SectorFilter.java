package com.localready.search.filter;

import com.localready.search.SupplierCandidate;

/** Supplier works in the given sector, e.g. "Kaynak". */
public record SectorFilter(String sector) implements SupplierFilter {

    @Override
    public boolean matches(SupplierCandidate candidate) {
        return Text.normalize(candidate.profile().sector()).equals(Text.normalize(sector));
    }
}
