package com.localready.notification.email;

import org.springframework.web.util.HtmlUtils;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.MessageFormatter;
import com.localready.notification.channel.Notice;

/** ConcreteProduct: an HTML mail. Texts contain user input (e.g. a reviewer's note), so they are escaped. */
public final class HtmlEmailFormatter implements MessageFormatter {

    @Override
    public Message format(Notice notice) {
        String html = """
                <h2>%s</h2>
                <p>%s</p>
                <p>Log in to LocalReady for details.</p>
                """.formatted(escape(notice.subject()), escape(notice.text()).replace("\n", "<br>"));
        return new Message(notice.subject(), html, notice.link());
    }

    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text, "UTF-8");
    }
}
