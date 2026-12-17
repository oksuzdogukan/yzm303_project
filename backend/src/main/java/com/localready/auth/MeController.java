package com.localready.auth;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Who am I?" endpoint. Useful for the frontend after login and for testing the JWT filter. */
@RestController
public class MeController {

    private final CurrentUserProvider users;

    public MeController(CurrentUserProvider users) {
        this.users = users;
    }

    /** Answers {"userId": 7, "role": "SUPPLIER", "organizationId": 3}; 401 without a valid login. */
    @GetMapping("/api/me")
    public CurrentUser me() {
        return users.current();
    }
}
