package com.localready.organization;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.localready.notification.channel.Recipient;
import com.localready.notification.port.RecipientDirectory;

/**
 * Who gets the notifications of a company: its enabled users, from the users table.
 * A disabled user gets nothing.
 *
 * <p>In the "dev" profile, com.localready.dev.DevRecipients is used instead.
 */
@Component
@Profile("!dev")
class OrganizationRecipients implements RecipientDirectory {

    private final UserRepository users;

    OrganizationRecipients(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Recipient> usersOf(long organizationId) {
        return users.findByOrganization_IdAndEnabledTrueOrderByIdAsc(organizationId).stream()
                .map(user -> new Recipient(user.getId(), user.getEmail()))
                .toList();
    }
}
