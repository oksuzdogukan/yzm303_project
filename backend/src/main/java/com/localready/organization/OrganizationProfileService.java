package com.localready.organization;

import java.time.Clock;
import java.time.Year;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

/**
 * The profile of the caller's own company: name, sector, city, founding year and size.
 * The founding year is what {@link SupplierExperience} turns into years of experience for the rule engine.
 */
@Service
public class OrganizationProfileService {

    /** Earliest founding year we accept; older values are almost certainly typing errors. */
    static final int EARLIEST_FOUNDED_YEAR = 1800;

    private final OrganizationRepository organizations;
    private final Clock clock;

    public OrganizationProfileService(OrganizationRepository organizations, Clock clock) {
        this.organizations = organizations;
        this.clock = clock;
    }

    /** Any user of the company may read its profile. */
    @Transactional(readOnly = true)
    public Organization profileOf(CurrentUser me) {
        return ownCompany(me);
    }

    /**
     * Only the company's SUPPLIER or BUYER user may change the profile; a reviewer may not.
     * The company always comes from the token, never from the request (shared-contracts.md, section 3).
     */
    @Transactional
    public Organization updateProfile(CurrentUser me, ProfileInput input) {
        if (!me.is(UserRole.SUPPLIER) && !me.is(UserRole.BUYER)) {
            throw new ForbiddenException("Only the company's SUPPLIER or BUYER user may change its profile");
        }
        int thisYear = Year.now(clock).getValue();
        Integer founded = input.foundedYear();
        if (founded != null && (founded < EARLIEST_FOUNDED_YEAR || founded > thisYear)) {
            throw new IllegalArgumentException(
                    "foundedYear must be between " + EARLIEST_FOUNDED_YEAR + " and " + thisYear);
        }
        if (input.employeeCount() != null && input.employeeCount() < 0) {
            throw new IllegalArgumentException("employeeCount must not be negative");
        }
        Organization company = ownCompany(me);
        company.updateProfile(input.name().trim(), blankToNull(input.sector()), blankToNull(input.city()),
                founded, input.employeeCount());
        return company;
    }

    private Organization ownCompany(CurrentUser me) {
        if (me.organizationId() == null) {
            throw new ForbiddenException("This user does not belong to an organization");
        }
        return organizations.findById(me.organizationId())
                .orElseThrow(() -> new OrganizationNotFoundException(me.organizationId()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** The editable fields; {@code sector}, {@code city}, {@code foundedYear} and {@code employeeCount} may be null. */
    public record ProfileInput(String name, String sector, String city, Integer foundedYear, Integer employeeCount) {
    }
}
