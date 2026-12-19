package com.localready.notification;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.Notice;
import com.localready.notification.channel.NotificationFactory;
import com.localready.notification.channel.Recipient;
import com.localready.notification.port.RecipientDirectory;

/**
 * Client of the Abstract Factory: sends a notice to every user of a company through every channel.
 * It knows only {@link NotificationFactory} and the two product interfaces, never a concrete channel.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final List<NotificationFactory> factories;
    private final RecipientDirectory recipients;

    public NotificationService(List<NotificationFactory> factories, RecipientDirectory recipients) {
        this.factories = List.copyOf(factories);
        this.recipients = recipients;
    }

    /** Never throws: one failing channel or address is logged and does not stop the others. */
    public void notifyOrganization(long organizationId, Notice notice) {
        List<Recipient> users;
        try {
            users = recipients.usersOf(organizationId);
        } catch (RuntimeException e) {
            log.error("No recipients for organization {}; '{}' not sent", organizationId, notice.subject(), e);
            return;
        }
        for (NotificationFactory factory : factories) {
            for (Recipient user : users) {
                send(factory, user, notice);
            }
        }
    }

    private void send(NotificationFactory factory, Recipient user, Notice notice) {
        try {
            Message message = factory.createFormatter().format(notice);
            factory.createSender().send(user, message);
        } catch (RuntimeException e) {
            log.error("{} could not notify user {}: '{}'",
                    factory.getClass().getSimpleName(), user.userId(), notice.subject(), e);
        }
    }
}
