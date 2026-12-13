package com.localready.dev;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.UnauthenticatedException;
import com.localready.shared.security.UserRole;

/**
 * DEV ONLY. Reads the user from the "X-Dev-User: ROLE:userId:organizationId" header,
 * e.g. "REVIEWER:5:30". Anyone can send any header, so this must never run outside "dev".
 */
@Component
@Profile("dev")
class DevHeaderCurrentUserProvider implements CurrentUserProvider {

    static final String HEADER = "X-Dev-User";

    @Override
    public CurrentUser current() {
        var attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        String value = attributes == null ? null : attributes.getRequest().getHeader(HEADER);
        if (value == null || value.isBlank()) {
            throw new UnauthenticatedException();
        }
        try {
            String[] parts = value.split(":", -1);
            UserRole role = UserRole.valueOf(parts[0]);
            long userId = Long.parseLong(parts[1]);
            Long organizationId = parts.length > 2 && !parts[2].isBlank() ? Long.valueOf(parts[2]) : null;
            return new CurrentUser(userId, role, organizationId);
        } catch (RuntimeException e) {
            throw new UnauthenticatedException();
        }
    }
}
