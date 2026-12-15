package com.localready.notification.channel;

import java.util.Objects;

/**
 * What happened, independent of the channel. Plain text: each formatter makes its own version.
 *
 * @param link page in the UI, e.g. "/assessments/5"; may be {@code null}
 */
public record Notice(String subject, String text, String link) {

    public Notice {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(text, "text");
    }
}
