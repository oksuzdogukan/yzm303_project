package com.localready.notification.email;

import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.MessageSender;
import com.localready.notification.channel.Recipient;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/** ConcreteProduct: sends the message as an HTML mail over SMTP. */
public final class SmtpMessageSender implements MessageSender {

    private final JavaMailSender mailSender;
    private final String from;

    public SmtpMessageSender(JavaMailSender mailSender, String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void send(Recipient recipient, Message message) {
        MimeMessage mail = mailSender.createMimeMessage();
        try {
            var helper = new MimeMessageHelper(mail, "UTF-8");
            helper.setFrom(from);
            helper.setTo(recipient.email());
            helper.setSubject(message.subject());
            helper.setText(message.body(), true);
        } catch (MessagingException e) {
            throw new MailPreparationException(e);
        }
        mailSender.send(mail);
    }
}
