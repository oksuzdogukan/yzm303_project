package com.localready.dev;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.localready.notification.channel.Recipient;
import com.localready.notification.port.RecipientDirectory;

/** DEV ONLY. The demo users as mail recipients, e.g. user1@demo.localready. Read the mails in Mailpit. */
@Component
@Profile("dev")
class DevRecipients implements RecipientDirectory {

    @Override
    public List<Recipient> usersOf(long organizationId) {
        return DevUsers.ALL.stream()
                .map(DevUsers.DevUser::user)
                .filter(user -> user.belongsTo(organizationId))
                .map(user -> new Recipient(user.userId(), "user" + user.userId() + "@demo.localready"))
                .toList();
    }
}
