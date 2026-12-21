package com.localready.organization;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

/**
 * What the platform admin manages (guide §1.3): every company and every user.
 * The admin can see them all and switch a user off and on again. A disabled user cannot log in
 * ({@code AuthService.login}) and gets no notifications ({@code OrganizationRecipients}).
 */
@Service
public class AdminService {

    private final OrganizationRepository organizations;
    private final UserRepository users;

    public AdminService(OrganizationRepository organizations, UserRepository users) {
        this.organizations = organizations;
        this.users = users;
    }

    /** A company as the admin sees it, with how many users it has. */
    public record CompanyView(Long id, String name, OrganizationType type, String sector, String city,
                              Integer foundedYear, long userCount) {
    }

    /** A user as the admin sees it. Never the password hash. */
    public record UserView(Long id, String email, String fullName, Role role,
                           Long organizationId, String organizationName, boolean enabled) {

        static UserView of(User user) {
            Organization company = user.getOrganization();
            return new UserView(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                    company == null ? null : company.getId(),
                    company == null ? null : company.getName(),
                    user.isEnabled());
        }
    }

    @Transactional(readOnly = true)
    public List<CompanyView> companies(CurrentUser me) {
        requireAdmin(me);
        Map<Long, Long> userCounts = users.findAll().stream()
                .filter(user -> user.getOrganization() != null)
                .collect(Collectors.groupingBy(user -> user.getOrganization().getId(), Collectors.counting()));
        return organizations.findAll(Sort.by("name")).stream()
                .map(company -> new CompanyView(company.getId(), company.getName(), company.getType(),
                        company.getSector(), company.getCity(), company.getFoundedYear(),
                        userCounts.getOrDefault(company.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserView> users(CurrentUser me) {
        requireAdmin(me);
        return users.findAll(Sort.by("id")).stream().map(UserView::of).toList();
    }

    /**
     * Switches a user off or on. The admin cannot switch off their own account, so the platform
     * never loses its last way in.
     */
    @Transactional
    public UserView setEnabled(CurrentUser me, long userId, boolean enabled) {
        requireAdmin(me);
        if (!enabled && me.userId() == userId) {
            throw new IllegalArgumentException("An admin cannot disable their own account");
        }
        User user = users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (enabled) {
            user.enable();
        } else {
            user.disable();
        }
        return UserView.of(user);
    }

    private static void requireAdmin(CurrentUser me) {
        if (!me.is(UserRole.ADMIN)) {
            throw new ForbiddenException("Only the admin may do this");
        }
    }
}
