package com.localready.notification.inapp;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.MessageSender;
import com.localready.notification.channel.Recipient;

/** ConcreteProduct: puts the message into the user's in-app list. */
public final class DatabaseMessageSender implements MessageSender {

    private final NotificationInbox inbox;

    public DatabaseMessageSender(NotificationInbox inbox) {
        this.inbox = inbox;
    }

    @Override
    public void send(Recipient recipient, Message message) {
        inbox.add(recipient.userId(), message);
    }
}
