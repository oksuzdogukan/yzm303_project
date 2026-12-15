package com.localready.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.MessageFormatter;
import com.localready.notification.channel.MessageSender;
import com.localready.notification.channel.Notice;
import com.localready.notification.channel.NotificationFactory;
import com.localready.notification.channel.Recipient;

class NotificationServiceTest {

    private static final Notice NOTICE = new Notice("Decision", "QUALIFIED", "/assessments/5");
    private static final Recipient ANA = new Recipient(1L, "ana@test.local");
    private static final Recipient BEN = new Recipient(2L, "ben@test.local");

    private final List<String> sent = new ArrayList<>();

    /** A fake family: its formatter marks the text, its sender remembers what it was given. */
    private NotificationFactory fake(MessageSender sender) {
        return new NotificationFactory() {
            @Override
            public MessageFormatter createFormatter() {
                return notice -> new Message(notice.subject(), "fake:" + notice.text(), notice.link());
            }

            @Override
            public MessageSender createSender() {
                return sender;
            }
        };
    }

    private void remember(Recipient recipient, Message message) {
        sent.add(recipient.userId() + " " + message.body());
    }

    @Test
    @DisplayName("TC-11: NotificationService sends through the factory it is given")
    void sendsThroughTheGivenFactory() {
        var service = new NotificationService(List.of(fake(this::remember)), organizationId -> List.of(ANA, BEN));

        service.notifyOrganization(10L, NOTICE);

        assertThat(sent).containsExactly("1 fake:QUALIFIED", "2 fake:QUALIFIED");
    }

    @Test
    void oneFailureDoesNotStopTheOthers() {
        MessageSender failsForAna = (recipient, message) -> {
            if (recipient.equals(ANA)) {
                throw new IllegalStateException("mail server down");
            }
            remember(recipient, message);
        };
        var service = new NotificationService(List.of(fake(failsForAna), fake(this::remember)),
                organizationId -> List.of(ANA, BEN));

        service.notifyOrganization(10L, NOTICE);

        assertThat(sent).containsExactly("2 fake:QUALIFIED", "1 fake:QUALIFIED", "2 fake:QUALIFIED");
    }

    @Test
    void missingRecipientsDoNotThrow() {
        var service = new NotificationService(List.of(fake(this::remember)), organizationId -> {
            throw new UnsupportedOperationException("not integrated yet");
        });

        assertThatCode(() -> service.notifyOrganization(10L, NOTICE)).doesNotThrowAnyException();
        assertThat(sent).isEmpty();
    }
}
