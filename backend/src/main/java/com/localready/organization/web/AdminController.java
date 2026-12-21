package com.localready.organization.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.localready.organization.AdminService;
import com.localready.organization.AdminService.CompanyView;
import com.localready.organization.AdminService.UserView;
import com.localready.shared.security.CurrentUserProvider;

/** The admin's view of all companies and users. Receives and delegates; the service checks the role. */
@RestController
@RequestMapping("/api/admin")
class AdminController {

    private final AdminService service;
    private final CurrentUserProvider currentUser;

    AdminController(AdminService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/companies")
    List<CompanyView> companies() {
        return service.companies(currentUser.current());
    }

    @GetMapping("/users")
    List<UserView> users() {
        return service.users(currentUser.current());
    }

    @PostMapping("/users/{id}/disable")
    UserView disable(@PathVariable long id) {
        return service.setEnabled(currentUser.current(), id, false);
    }

    @PostMapping("/users/{id}/enable")
    UserView enable(@PathVariable long id) {
        return service.setEnabled(currentUser.current(), id, true);
    }
}
