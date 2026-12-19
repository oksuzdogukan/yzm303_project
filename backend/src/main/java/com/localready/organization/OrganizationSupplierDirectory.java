package com.localready.organization;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.localready.search.port.SupplierDirectory;

/**
 * The supplier companies search can find: every organization of type SUPPLIER, with the sector
 * and city of its profile. Buyers are never listed.
 *
 * <p>In the "dev" profile, com.localready.dev.DevData is used instead.
 */
@Component
@Profile("!dev")
class OrganizationSupplierDirectory implements SupplierDirectory {

    private final OrganizationRepository organizations;

    OrganizationSupplierDirectory(OrganizationRepository organizations) {
        this.organizations = organizations;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierProfile> allSuppliers() {
        return organizations.findByTypeOrderByNameAsc(OrganizationType.SUPPLIER).stream()
                .map(OrganizationSupplierDirectory::profileOf)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SupplierProfile> find(long supplierId) {
        return organizations.findById(supplierId)
                .filter(company -> company.getType() == OrganizationType.SUPPLIER)
                .map(OrganizationSupplierDirectory::profileOf);
    }

    private static SupplierProfile profileOf(Organization company) {
        return new SupplierProfile(company.getId(), company.getName(), company.getSector(), company.getCity());
    }
}
