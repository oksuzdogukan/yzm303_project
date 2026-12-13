package com.localready.search.port;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Temporary stand-in until the organization module is merged. Fails loudly (HTTP 501).
 * Organization module (Berivan): add a {@link SupplierDirectory} bean, then delete this class.
 */
@Configuration
class NotIntegratedYetSearch {

    @Bean
    SupplierDirectory supplierDirectory() {
        return new SupplierDirectory() {
            @Override
            public List<SupplierProfile> allSuppliers() {
                throw notYet();
            }

            @Override
            public Optional<SupplierProfile> find(long supplierId) {
                throw notYet();
            }
        };
    }

    private static UnsupportedOperationException notYet() {
        return new UnsupportedOperationException("The organization module is not integrated yet");
    }
}
