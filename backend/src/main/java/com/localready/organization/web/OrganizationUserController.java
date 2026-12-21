package com.localready.organization.web;

import com.localready.organization.OrganizationUserService;
import com.localready.organization.Passwords;
import com.localready.organization.User;
import com.localready.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Users of the caller's own organization. Receives, validates, delegates; no business logic. */
@RestController
@RequestMapping("/api/organization/users")
class OrganizationUserController {

    /** DTO: a new reviewer. The buyer gives a first password and passes it on. */
    record NewReviewerRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(min = Passwords.MIN_LENGTH, max = Passwords.MAX_LENGTH) String password) {
    }

    /** DTO: never the entity, never the password hash. */
    record OrganizationUserResponse(Long id, String email, String fullName, String role) {
        static OrganizationUserResponse from(User user) {
            return new OrganizationUserResponse(user.getId(), user.getEmail(),
                    user.getFullName(), user.getRole().name());
        }
    }

    private final OrganizationUserService service;
    private final CurrentUserProvider currentUser;

    OrganizationUserController(OrganizationUserService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/reviewers")
    @ResponseStatus(HttpStatus.CREATED)
    OrganizationUserResponse addReviewer(@Valid @RequestBody NewReviewerRequest request) {
        User reviewer = service.addReviewer(currentUser.current(),
                request.email(), request.fullName(), request.password());
        return OrganizationUserResponse.from(reviewer);
    }

    @GetMapping
    List<OrganizationUserResponse> list() {
        return service.usersOf(currentUser.current()).stream()
                .map(OrganizationUserResponse::from)
                .toList();
    }
}
