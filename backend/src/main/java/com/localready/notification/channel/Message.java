package com.localready.notification.channel;

/** A {@link Notice} formatted for one channel: HTML for e-mail, short plain text for in-app. */
public record Message(String subject, String body, String link) {
}
