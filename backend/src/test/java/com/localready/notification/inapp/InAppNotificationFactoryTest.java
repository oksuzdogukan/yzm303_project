package com.localready.notification.inapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;

import com.localready.notification.channel.Notice;

class InAppNotificationFactoryTest {

    private final InAppNotificationFactory factory = new InAppNotificationFactory(mock(NotificationInbox.class));

    @Test
    void createsTheInAppFamily() {
        assertThat(factory.createFormatter()).isInstanceOf(ShortTextFormatter.class);
        assertThat(factory.createSender()).isInstanceOf(DatabaseMessageSender.class);
    }

    @Test
    void longTextIsCutToTheColumnLength() {
        var formatter = factory.createFormatter();

        assertThat(formatter.format(new Notice("s", "a".repeat(500), null)).body()).hasSize(500).endsWith("a");
        assertThat(formatter.format(new Notice("s", "a".repeat(2000), null)).body()).hasSize(500).endsWith("…");
    }
}
