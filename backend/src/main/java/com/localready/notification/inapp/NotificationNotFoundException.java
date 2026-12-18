package com.localready.notification.inapp;

/** Mapped to 404. */
public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException(long id) {
        super("Notification " + id + " not found");
    }
}
