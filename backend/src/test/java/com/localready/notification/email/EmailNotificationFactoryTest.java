package com.localready.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import com.localready.notification.channel.Message;
import com.localready.notification.channel.Notice;

class EmailNotificationFactoryTest {

    private final EmailNotificationFactory factory =
            new EmailNotificationFactory(mock(JavaMailSender.class), "from@test.local");

    @Test
    @DisplayName("TC-10: EmailNotificationFactory creates the consistent e-mail family")
    void createsTheEmailFamily() {
        assertThat(factory.createFormatter()).isInstanceOf(HtmlEmailFormatter.class);
        assertThat(factory.createSender()).isInstanceOf(SmtpMessageSender.class);
    }

    @Test
    void userInputIsEscapedInHtml() {
        Message message = factory.createFormatter()
                .format(new Notice("Changes requested", "<script>x</script>\nISO 45001 yükleyin", null));

        assertThat(message.body())
                .contains("&lt;script&gt;x&lt;/script&gt;<br>ISO 45001 yükleyin")
                .doesNotContain("<script>");
    }
}
