package com.localready.organization;

import java.time.Clock;
import java.time.Year;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How many years a supplier company has been working, from the founding year of its profile. */
@Service
public class SupplierExperience {

    private final OrganizationRepository organizations;
    private final Clock clock;

    public SupplierExperience(OrganizationRepository organizations, Clock clock) {
        this.organizations = organizations;
        this.clock = clock;
    }

    /** {@code null} if the company is unknown or has not stated its founding year. */
    @Transactional(readOnly = true)
    public Integer yearsOf(long organizationId) {
        return organizations.findById(organizationId)
                .map(Organization::getFoundedYear)
                .map(foundedYear -> Year.now(clock).getValue() - foundedYear)
                .orElse(null);
    }
}
