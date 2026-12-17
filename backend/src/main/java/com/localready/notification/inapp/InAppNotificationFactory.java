package com.localready.notification.inapp;

import org.springframework.stereotype.Component;

import com.localready.notification.channel.MessageFormatter;
import com.localready.notification.channel.MessageSender;
import com.localready.notification.channel.NotificationFactory;

/** ConcreteFactory of the in-app family: short text + database. */
@Component
public class InAppNotificationFactory implements NotificationFactory {

    private final NotificationInbox inbox;

    public InAppNotificationFactory(NotificationInbox inbox) {
        this.inbox = inbox;
    }

    @Override
    public MessageFormatter createFormatter() {
        return new ShortTextFormatter();
    }

    @Override
    public MessageSender createSender() {
        return new DatabaseMessageSender(inbox);
    }
}
