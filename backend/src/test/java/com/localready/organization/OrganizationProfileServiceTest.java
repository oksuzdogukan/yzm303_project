package com.localready.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.localready.organization.OrganizationProfileService.ProfileInput;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

@ExtendWith(MockitoExtension.class)
class OrganizationProfileServiceTest {

    private static final CurrentUser SUPPLIER = new CurrentUser(1L, UserRole.SUPPLIER, 10L);
    private static final CurrentUser REVIEWER = new CurrentUser(5L, UserRole.REVIEWER, 30L);
    private static final CurrentUser ADMIN = new CurrentUser(9L, UserRole.ADMIN, null);
    private static final Clock TODAY = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);

    @Mock OrganizationRepository organizations;
    OrganizationProfileService service;
    Organization company;

    @BeforeEach
    void setUp() {
        service = new OrganizationProfileService(organizations, TODAY);
        company = new Organization("Demir Metal", OrganizationType.SUPPLIER);
    }

    @Test
    @DisplayName("A supplier updates its own profile; text is trimmed and blank fields become empty")
    void supplierUpdatesOwnProfile() {
        when(organizations.findById(10L)).thenReturn(Optional.of(company));

        Organization saved = service.updateProfile(SUPPLIER,
                new ProfileInput("  Demir Metal Ltd. ", " Welding ", "  ", 2018, 45));

        assertThat(saved.getName()).isEqualTo("Demir Metal Ltd.");
        assertThat(saved.getSector()).isEqualTo("Welding");
        assertThat(saved.getCity()).isNull();
        assertThat(saved.getFoundedYear()).isEqualTo(2018);
        assertThat(saved.getEmployeeCount()).isEqualTo(45);
    }

    @Test
    @DisplayName("The founding year may be this year, but not next year")
    void foundingYearUpToThisYear() {
        when(organizations.findById(10L)).thenReturn(Optional.of(company));

        assertThat(service.updateProfile(SUPPLIER, input(2026)).getFoundedYear()).isEqualTo(2026);
        assertThatThrownBy(() -> service.updateProfile(SUPPLIER, input(2027)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("foundedYear must be between 1800 and 2026");
    }

    @Test
    @DisplayName("A founding year before 1800 is refused as a typing error")
    void foundingYearTooEarly() {
        assertThatThrownBy(() -> service.updateProfile(SUPPLIER, input(1799)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(organizations);
    }

    @Test
    @DisplayName("A negative number of employees is refused")
    void negativeEmployeeCount() {
        assertThatThrownBy(() -> service.updateProfile(SUPPLIER, new ProfileInput("Demir Metal", null, null, 2018, -1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("employeeCount must not be negative");
    }

    @Test
    @DisplayName("A reviewer may read the company profile but not change it")
    void reviewerReadsButCannotUpdate() {
        Organization buyer = new Organization("Akin Makine", OrganizationType.BUYER);
        when(organizations.findById(30L)).thenReturn(Optional.of(buyer));

        assertThat(service.profileOf(REVIEWER)).isSameAs(buyer);
        assertThatThrownBy(() -> service.updateProfile(REVIEWER, input(2000)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("An admin has no company, so has no profile")
    void adminHasNoProfile() {
        assertThatThrownBy(() -> service.profileOf(ADMIN)).isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(organizations);
    }

    @Test
    @DisplayName("A company missing from the table is reported as not found")
    void unknownCompany() {
        when(organizations.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.profileOf(SUPPLIER))
                .isInstanceOf(OrganizationNotFoundException.class)
                .hasMessage("Organization 10 not found");
    }

    private static ProfileInput input(int foundedYear) {
        return new ProfileInput("Demir Metal", "Welding", "Konya", foundedYear, 45);
    }
}
