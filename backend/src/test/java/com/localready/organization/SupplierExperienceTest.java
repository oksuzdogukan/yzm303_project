package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class SupplierExperienceTest {

    private static final Clock DEC_2026 = Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC);

    private final OrganizationRepository organizations = mock(OrganizationRepository.class);
    private final SupplierExperience experience = new SupplierExperience(organizations, DEC_2026);

    private static Organization supplierFoundedIn(Integer year) {
        Organization supplier = new Organization("Yıldız Kaynak", OrganizationType.SUPPLIER);
        supplier.updateProfile("Yıldız Kaynak", "Welding", "Kocaeli", year, 12);
        return supplier;
    }

    @Test
    void yearsSinceTheFoundingYear() {
        when(organizations.findById(10L)).thenReturn(Optional.of(supplierFoundedIn(2018)));

        assertThat(experience.yearsOf(10L)).isEqualTo(8);
    }

    @Test
    void unknownWhenTheFoundingYearIsNotStated() {
        when(organizations.findById(10L)).thenReturn(Optional.of(supplierFoundedIn(null)));

        assertThat(experience.yearsOf(10L)).isNull();
    }

    @Test
    void unknownForAnUnknownCompany() {
        when(organizations.findById(99L)).thenReturn(Optional.empty());

        assertThat(experience.yearsOf(99L)).isNull();
    }
}
