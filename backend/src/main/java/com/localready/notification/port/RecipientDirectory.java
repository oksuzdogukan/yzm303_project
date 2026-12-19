package com.localready.notification.port;

import java.util.List;

import com.localready.notification.channel.Recipient;

/** What the notification module needs from the organization module, which implements this. */
public interface RecipientDirectory {

    /** The enabled users of a supplier or buyer company; empty if there are none. */
    List<Recipient> usersOf(long organizationId);
}
