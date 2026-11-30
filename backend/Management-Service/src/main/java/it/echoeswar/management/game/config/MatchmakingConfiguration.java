package it.echoeswar.management.game.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables external matchmaking configuration and its scheduler.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(MatchmakingProperties.class)
public class MatchmakingConfiguration {
}
