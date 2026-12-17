package com.localready.document.expiry;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} methods, here the daily {@link ExpiryCheckJob}. */
@Configuration
@EnableScheduling
class SchedulingConfig {
}
