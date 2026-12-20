package com.localready.organization.web;

import com.localready.organization.Organization;
import com.localready.organization.OrganizationProfileService;
import com.localready.organization.OrganizationProfileService.ProfileInput;
import com.localready.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The profile of the caller's own company. Receives, validates, delegates; no business logic. */
@RestController
@RequestMapping("/api/organization/profile")
class OrganizationProfileController {

    /** DTO: the editable fields. The founding year range is checked by the service, which knows today. */
    record ProfileRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 100) String sector,
            @Size(max = 100) String city,
            Integer foundedYear,
            @PositiveOrZero Integer employeeCount) {

        ProfileInput toInput() {
            return new ProfileInput(name, sector, city, foundedYear, employeeCount);
        }
    }

    /** DTO: the company as the profile page shows it. */
    record ProfileResponse(Long id, String name, String type, String sector, String city,
                           Integer foundedYear, Integer employeeCount) {
        static ProfileResponse from(Organization company) {
            return new ProfileResponse(company.getId(), company.getName(), company.getType().name(),
                    company.getSector(), company.getCity(), company.getFoundedYear(), company.getEmployeeCount());
        }
    }

    private final OrganizationProfileService service;
    private final CurrentUserProvider currentUser;

    OrganizationProfileController(OrganizationProfileService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    ProfileResponse get() {
        return ProfileResponse.from(service.profileOf(currentUser.current()));
    }

    @PutMapping
    ProfileResponse update(@Valid @RequestBody ProfileRequest request) {
        return ProfileResponse.from(service.updateProfile(currentUser.current(), request.toInput()));
    }
}
