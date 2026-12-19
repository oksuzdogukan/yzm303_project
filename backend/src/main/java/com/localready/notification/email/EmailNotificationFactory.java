package com.localready.notification.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.localready.notification.channel.MessageFormatter;
import com.localready.notification.channel.MessageSender;
import com.localready.notification.channel.NotificationFactory;

/** ConcreteFactory of the e-mail family: HTML text + SMTP. */
@Component
public class EmailNotificationFactory implements NotificationFactory {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailNotificationFactory(JavaMailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public MessageFormatter createFormatter() {
        return new HtmlEmailFormatter();
    }

    @Override
    public MessageSender createSender() {
        return new SmtpMessageSender(mailSender, from);
    }
}
