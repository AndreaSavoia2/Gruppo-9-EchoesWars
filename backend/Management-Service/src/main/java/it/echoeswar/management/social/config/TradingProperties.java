package it.echoeswar.management.social.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configurable constraints for friend-to-friend card trading.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "trading")
public class TradingProperties {

    @Min(value = 1, message = "At least one completed valid match is required to unlock trading.")
    private int requiredValidMatches = 10;

    @NotNull(message = "The trade cooldown is required.")
    private Duration cooldown = Duration.ofHours(48);

    @NotNull(message = "The trade proposal expiration is required.")
    private Duration proposalExpiration = Duration.ofHours(24);

    /**
     * The business rule deliberately permits exactly one pending proposal per sender.
     * The upper bound keeps the configuration aligned with the database partial unique index.
     */
    @Min(value = 1, message = "At least one active outgoing proposal must be allowed.")
    @Max(value = 1, message = "A user can have at most one active outgoing proposal.")
    private int maxActiveOutgoingProposals = 1;

    @NotNull(message = "The trade expiration scheduler delay is required.")
    private Duration expirationSchedulerDelay = Duration.ofMinutes(1);

    @AssertTrue(message = "Trading durations must be positive.")
    public boolean isDurationsValid() {
        return cooldown != null && cooldown.isPositive()
                && proposalExpiration != null && proposalExpiration.isPositive()
                && expirationSchedulerDelay != null && expirationSchedulerDelay.isPositive();
    }
}
