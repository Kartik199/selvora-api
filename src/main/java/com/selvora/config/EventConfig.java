package com.selvora.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * EventConfig - Configuration for event-driven architecture.
 *
 * @EnableScheduling activates @Scheduled methods, particularly
 * the OutboxPoller that runs every 5 seconds.
 */
@Configuration
@EnableScheduling
public class EventConfig {
    // Configuration is done via annotations and application.yml
}