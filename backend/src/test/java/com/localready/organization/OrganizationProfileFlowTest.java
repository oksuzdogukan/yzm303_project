package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Year;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.localready.TestcontainersConfiguration;
import com.localready.organization.OrganizationProfileService.ProfileInput;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.UserRole;

import jakarta.persistence.EntityManager;

/** The founding year a supplier enters reaches the rule engine as years of experience (PostgreSQL, not the dev profile). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class OrganizationProfileFlowTest {

    @Autowired OrganizationProfileService profiles;
    @Autowired SupplierExperience experience;
    @Autowired OrganizationRepository organizations;
    @Autowired Clock clock;
    @Autowired EntityManager entityManager;

    @Test
    void foundingYearBecomesYearsOfExperience() {
        Organization supplier = organizations.save(new Organization("Demir Metal", OrganizationType.SUPPLIER));
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPPLIER, supplier.getId());
        assertThat(experience.yearsOf(supplier.getId())).isNull();

        int foundedYear = Year.now(clock).getValue() - 8;
        profiles.updateProfile(owner, new ProfileInput("Demir Metal", "Welding", "Konya", foundedYear, 45));
        // Write to PostgreSQL and forget the cached entity, so the next read comes from the table.
        entityManager.flush();
        entityManager.clear();

        assertThat(experience.yearsOf(supplier.getId())).isEqualTo(8);
        assertThat(profiles.profileOf(owner).getCity()).isEqualTo("Konya");
    }
}
