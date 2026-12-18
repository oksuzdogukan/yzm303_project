package com.localready.notification.channel;

/** AbstractProduct: turns a notice into a message for one channel. */
public interface MessageFormatter {

    Message format(Notice notice);
}
