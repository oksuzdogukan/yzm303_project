package com.localready.organization.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.localready.organization.AdminService;
import com.localready.organization.AdminService.UserView;
import com.localready.organization.Role;
import com.localready.organization.UserNotFoundException;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

@WebMvcTest(AdminController.class)
// Security filters off: this test checks the controller with a fake CurrentUserProvider.
// Login itself is tested in auth.JwtSecurityTest.
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    private static final CurrentUser ADMIN = new CurrentUser(1L, UserRole.ADMIN, null);
    private static final CurrentUser BUYER = new CurrentUser(4L, UserRole.BUYER, 30L);

    @Autowired MockMvc mvc;
    @MockitoBean AdminService service;
    @MockitoBean CurrentUserProvider users;

    @Test
    void adminListsUsers() throws Exception {
        when(users.current()).thenReturn(ADMIN);
        when(service.users(ADMIN)).thenReturn(List.of(
                new UserView(2L, "ali@abc.com", "Ali Veli", Role.SUPPLIER, 10L, "ABC Kaynak", true)));

        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("ali@abc.com"))
                .andExpect(jsonPath("$[0].organizationName").value("ABC Kaynak"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void adminDisablesAUser() throws Exception {
        when(users.current()).thenReturn(ADMIN);
        when(service.setEnabled(ADMIN, 2L, false)).thenReturn(
                new UserView(2L, "ali@abc.com", "Ali Veli", Role.SUPPLIER, 10L, "ABC Kaynak", false));

        mvc.perform(post("/api/admin/users/2/disable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void anotherRoleIs403() throws Exception {
        when(users.current()).thenReturn(BUYER);
        when(service.users(BUYER)).thenThrow(new ForbiddenException("Only the admin may do this"));

        mvc.perform(get("/api/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    void ownAccountIs400AndUnknownUserIs404() throws Exception {
        when(users.current()).thenReturn(ADMIN);
        when(service.setEnabled(ADMIN, 1L, false))
                .thenThrow(new IllegalArgumentException("An admin cannot disable their own account"));
        when(service.setEnabled(ADMIN, 99L, false)).thenThrow(new UserNotFoundException(99L));

        mvc.perform(post("/api/admin/users/1/disable")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/users/99/disable")).andExpect(status().isNotFound());
    }
}
