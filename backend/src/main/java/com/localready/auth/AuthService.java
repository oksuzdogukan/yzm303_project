package com.localready.auth;

import com.localready.organization.Organization;
import com.localready.organization.OrganizationRepository;
import com.localready.organization.OrganizationType;
import com.localready.organization.Role;
import com.localready.organization.User;
import com.localready.organization.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // Dependencies come through the constructor (DIP), not created with "new".
    public AuthService(UserRepository users,
                       OrganizationRepository organizations,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.users = users;
        this.organizations = organizations;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        // Only suppliers and buyers can sign up themselves.
        // REVIEWER and ADMIN accounts are created by someone who is already trusted.
        if (request.role() != Role.SUPPLIER && request.role() != Role.BUYER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only SUPPLIER or BUYER can self-register");
        }

        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        OrganizationType type = request.role() == Role.SUPPLIER
                ? OrganizationType.SUPPLIER
                : OrganizationType.BUYER;
        Organization organization = organizations.save(
                new Organization(request.organizationName().trim(), type));

        String hash = passwordEncoder.encode(request.password());
        User user = users.save(new User(email, hash, request.fullName().trim(),
                request.role(), organization));

        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();

        // Same message for "no such user" and "wrong password", so an attacker
        // cannot find out which e-mail addresses are registered.
        User user = users.findByEmail(email)
                .filter(User::isEnabled)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        return LoginResponse.bearer(jwtService.generateToken(user), UserResponse.from(user));
    }
}