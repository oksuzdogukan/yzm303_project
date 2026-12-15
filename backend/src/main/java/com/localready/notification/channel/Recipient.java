package com.localready.notification.channel;

import java.util.Objects;

/** One user to notify. */
public record Recipient(long userId, String email) {

    public Recipient {
        Objects.requireNonNull(email, "email");
    }
}
