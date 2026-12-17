package com.localready.organization;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The users of one organization. A buyer adds the reviewers who assess applications
 * for the buyer's company (roles: section 1.3 of the guide).
 */
@Service
public class OrganizationUserService {

    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final PasswordEncoder passwordEncoder;

    public OrganizationUserService(UserRepository users,
                                   OrganizationRepository organizations,
                                   PasswordEncoder passwordEncoder) {
        this.users = users;
        this.organizations = organizations;
        this.passwordEncoder = passwordEncoder;
    }

    /** Only a BUYER may do this, and the reviewer always joins the buyer's own company. */
    @Transactional
    public User addReviewer(CurrentUser me, String email, String fullName, String initialPassword) {
        if (!me.is(UserRole.BUYER)) {
            throw new ForbiddenException("Only BUYER users may add reviewers");
        }
        String normalized = Emails.normalize(email);
        if (users.existsByEmail(normalized)) {
            throw new EmailAlreadyUsedException(normalized);
        }
        // The organization comes from the token, never from the request body (shared-contracts.md, section 3).
        Organization company = organizations.getReferenceById(me.organizationId());
        User reviewer = new User(normalized, passwordEncoder.encode(initialPassword),
                fullName.trim(), Role.REVIEWER, company);
        return users.save(reviewer);
    }

    /** Everyone in the caller's own company. */
    @Transactional(readOnly = true)
    public List<User> usersOf(CurrentUser me) {
        if (me.organizationId() == null) {
            throw new ForbiddenException("This user does not belong to an organization");
        }
        return users.findByOrganization_IdOrderByFullNameAsc(me.organizationId());
    }
}
