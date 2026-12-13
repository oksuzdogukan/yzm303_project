package com.localready.search.filter;

import com.localready.search.SupplierCandidate;

/**
 * One search condition (FR-12). Each condition is its own small class.
 *
 * <p>Open/Closed: a new way to search (e.g. minimum employee count) is a new class
 * implementing this interface; SearchService and the existing filters do not change.
 * The service keeps a supplier only if every active filter matches (AND).
 */
public interface SupplierFilter {

    boolean matches(SupplierCandidate candidate);
}
