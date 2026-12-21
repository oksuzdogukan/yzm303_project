package com.localready.organization.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.localready.organization.EmailAlreadyUsedException;
import com.localready.organization.Organization;
import com.localready.organization.OrganizationType;
import com.localready.organization.OrganizationUserService;
import com.localready.organization.Role;
import com.localready.organization.User;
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

@WebMvcTest(OrganizationUserController.class)
// Security filters off: this test checks the controller with a fake CurrentUserProvider.
// Login itself is tested in auth.JwtSecurityTest.
@AutoConfigureMockMvc(addFilters = false)
class OrganizationUserControllerTest {

    private static final CurrentUser BUYER = new CurrentUser(4L, UserRole.BUYER, 30L);
    private static final String BODY =
            "{\"email\":\"ayse@anadolu.com\",\"fullName\":\"Ayşe Yılmaz\",\"password\":\"ayse-ilk-sifre-2026\"}";

    @Autowired MockMvc mvc;
    @MockitoBean OrganizationUserService service;
    @MockitoBean CurrentUserProvider users;

    @Test
    void addReviewerAnswers201WithoutPassword() throws Exception {
        when(users.current()).thenReturn(BUYER);
        User saved = new User("ayse@anadolu.com", "bcrypt-hash", "Ayşe Yılmaz", Role.REVIEWER,
                new Organization("Anadolu Makina", OrganizationType.BUYER));
        ReflectionTestUtils.setField(saved, "id", 12L);
        when(service.addReviewer(BUYER, "ayse@anadolu.com", "Ayşe Yılmaz", "ayse-ilk-sifre-2026")).thenReturn(saved);

        mvc.perform(post("/api/organization/users/reviewers")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.role").value("REVIEWER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shortPasswordIs400() throws Exception {
        mvc.perform(post("/api/organization/users/reviewers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ayse@anadolu.com\",\"fullName\":\"Ayşe\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());
        verify(service, never()).addReviewer(any(), anyString(), anyString(), anyString());
    }

    @Test
    void takenEmailIs409() throws Exception {
        when(users.current()).thenReturn(BUYER);
        when(service.addReviewer(any(), anyString(), anyString(), anyString()))
                .thenThrow(new EmailAlreadyUsedException("ayse@anadolu.com"));

        mvc.perform(post("/api/organization/users/reviewers")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void passwordOf14CharactersIs400And15IsAccepted() throws Exception {
        // A-21 / D-12: at least 15 characters for a single-factor password
        String fourteen = "abcdefghijklmn";
        String fifteen = "abcdefghijklmno";
        mvc.perform(post("/api/organization/users/reviewers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ayse@anadolu.com\",\"fullName\":\"Ayşe\",\"password\":\"" + fourteen + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());

        when(users.current()).thenReturn(BUYER);
        User saved = new User("ayse@anadolu.com", "bcrypt-hash", "Ayşe", Role.REVIEWER,
                new Organization("Anadolu Makina", OrganizationType.BUYER));
        ReflectionTestUtils.setField(saved, "id", 13L);
        when(service.addReviewer(BUYER, "ayse@anadolu.com", "Ayşe", fifteen)).thenReturn(saved);
        mvc.perform(post("/api/organization/users/reviewers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ayse@anadolu.com\",\"fullName\":\"Ayşe\",\"password\":\"" + fifteen + "\"}"))
                .andExpect(status().isCreated());
    }
}
