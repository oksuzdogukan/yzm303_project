package com.localready.organization.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.localready.organization.Organization;
import com.localready.organization.OrganizationNotFoundException;
import com.localready.organization.OrganizationProfileService;
import com.localready.organization.OrganizationProfileService.ProfileInput;
import com.localready.organization.OrganizationType;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrganizationProfileController.class)
// Security filters off: this test checks the controller with a fake CurrentUserProvider.
@AutoConfigureMockMvc(addFilters = false)
class OrganizationProfileControllerTest {

    private static final CurrentUser SUPPLIER = new CurrentUser(1L, UserRole.SUPPLIER, 10L);

    @Autowired MockMvc mvc;
    @MockitoBean OrganizationProfileService service;
    @MockitoBean CurrentUserProvider users;

    @Test
    void getAnswersTheCompanyProfile() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);
        when(service.profileOf(SUPPLIER)).thenReturn(company(2018));

        mvc.perform(get("/api/organization/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Demir Metal"))
                .andExpect(jsonPath("$.type").value("SUPPLIER"))
                .andExpect(jsonPath("$.foundedYear").value(2018));
    }

    @Test
    void putPassesTheFieldsToTheService() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);
        ProfileInput input = new ProfileInput("Demir Metal", "Welding", "Konya", 2018, 45);
        when(service.updateProfile(SUPPLIER, input)).thenReturn(company(2018));

        mvc.perform(put("/api/organization/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demir Metal\",\"sector\":\"Welding\",\"city\":\"Konya\","
                                + "\"foundedYear\":2018,\"employeeCount\":45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.foundedYear").value(2018));
    }

    @Test
    void blankNameIs400() throws Exception {
        mvc.perform(put("/api/organization/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"foundedYear\":2018}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").exists());
        verify(service, never()).updateProfile(any(), any());
    }

    @Test
    void foundingYearOutOfRangeIs400() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);
        when(service.updateProfile(any(), any()))
                .thenThrow(new IllegalArgumentException("foundedYear must be between 1800 and 2026"));

        mvc.perform(put("/api/organization/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demir Metal\",\"foundedYear\":2027}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("foundedYear must be between 1800 and 2026"));
    }

    @Test
    void unknownCompanyIs404() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);
        when(service.profileOf(SUPPLIER)).thenThrow(new OrganizationNotFoundException(10L));

        mvc.perform(get("/api/organization/profile")).andExpect(status().isNotFound());
    }

    private static Organization company(int foundedYear) {
        Organization company = new Organization("Demir Metal", OrganizationType.SUPPLIER);
        ReflectionTestUtils.setField(company, "id", 10L);
        company.updateProfile("Demir Metal", "Welding", "Konya", foundedYear, 45);
        return company;
    }
}
