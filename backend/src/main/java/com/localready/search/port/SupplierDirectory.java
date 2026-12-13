package com.localready.search.port;

import java.util.List;
import java.util.Optional;

/**
 * Supplier companies with their profile fields. Implemented by the organization module (Berivan).
 */
public interface SupplierDirectory {

    List<SupplierProfile> allSuppliers();

    Optional<SupplierProfile> find(long supplierId);

    /** What search needs from a supplier's profile. sector and city may be {@code null}. */
    record SupplierProfile(long id, String name, String sector, String city) {
    }
}
