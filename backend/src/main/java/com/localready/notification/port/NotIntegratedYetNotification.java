package com.localready.notification.port;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Temporary stand-in until the organization module is merged. NotificationService logs the
 * failure, so assessments keep working but nobody is notified.
 * Organization module (Berivan): add a {@link RecipientDirectory} bean, then delete this class.
 */
@Configuration
@Profile("!dev")   // in the dev profile, com.localready.dev provides a fake instead
class NotIntegratedYetNotification {

    @Bean
    RecipientDirectory recipientDirectory() {
        return organizationId -> {
            throw new UnsupportedOperationException("The organization module is not integrated yet");
        };
    }
}
