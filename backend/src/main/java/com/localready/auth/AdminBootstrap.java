package com.localready.auth;

import com.localready.organization.Emails;
import com.localready.organization.Passwords;
import com.localready.organization.Role;
import com.localready.organization.User;
import com.localready.organization.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Nobody can register as ADMIN, so the first admin is created here at startup,
 * from ADMIN_EMAIL and ADMIN_PASSWORD. Runs only if there is no admin yet and a password is set.
 */
@Component
class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    AdminBootstrap(UserRepository users,
                   PasswordEncoder passwordEncoder,
                   @Value("${app.admin.email:}") String email,
                   @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        createAdminIfMissing();
    }

    /** @return true if an admin was created */
    boolean createAdminIfMissing() {
        if (password == null || password.isBlank() || email == null || email.isBlank()) {
            return false;
        }
        if (users.existsByRole(Role.ADMIN)) {
            return false;
        }
        // Same length rule as every other password (A-21). Failing at startup is clearer than an admin
        // account that silently breaks the rule.
        if (!Passwords.hasValidLength(password)) {
            throw new IllegalStateException("ADMIN_PASSWORD must have " + Passwords.MIN_LENGTH
                    + " to " + Passwords.MAX_LENGTH + " characters");
        }
        String normalized = Emails.normalize(email);
        users.save(new User(normalized, passwordEncoder.encode(password), "Administrator", Role.ADMIN, null));
        log.info("Created the first admin account: {}", normalized);
        return true;
    }
}
