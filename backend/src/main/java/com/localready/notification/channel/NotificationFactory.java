package com.localready.notification.channel;

/**
 * AbstractFactory: creates a formatter and a sender that belong together.
 *
 * <p>The two products must match: HTML goes to e-mail, short text goes to the in-app list.
 * Because both come from the same factory, they cannot be mixed up. A new channel (e.g. SMS)
 * is a new factory bean; NotificationService does not change (OCP).
 */
public interface NotificationFactory {

    MessageFormatter createFormatter();

    MessageSender createSender();
}
