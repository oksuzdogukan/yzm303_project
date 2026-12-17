package com.localready.notification.inapp;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.MessageFormatter;
import com.localready.notification.channel.Notice;

/** ConcreteProduct: plain text, cut to what the notification list can show. */
public final class ShortTextFormatter implements MessageFormatter {

    /** Same as the column length in V7__notification.sql. */
    static final int MAX_LENGTH = 500;

    @Override
    public Message format(Notice notice) {
        String text = notice.text();
        if (text.length() > MAX_LENGTH) {
            text = text.substring(0, MAX_LENGTH - 1) + "…";
        }
        return new Message(notice.subject(), text, notice.link());
    }
}
