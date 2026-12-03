package it.echoeswar.management.game.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables external matchmaking configuration and the periodic queue scheduler.
 *
 * <p>{@link MatchmakingProperties} binds the {@code game.matchmaking} configuration prefix and
 * validates its thresholds during application startup. Scheduling is enabled here so the queue
 * processing component can periodically expire and pair requests.</p>
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(MatchmakingProperties.class)
public class MatchmakingConfiguration {
}
