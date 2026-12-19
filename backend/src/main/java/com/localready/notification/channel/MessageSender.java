package com.localready.notification.channel;

/** AbstractProduct: delivers a message through one channel. May throw; NotificationService handles it. */
public interface MessageSender {

    void send(Recipient recipient, Message message);
}
