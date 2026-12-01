package it.echoeswar.management.game.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * Holds the configurable matchmaking queue parameters.
 *
 * <p>Thresholds are ordered by increasing wait time. The final threshold can be
 * unlimited to allow matching before a request expires.</p>
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "game.matchmaking")
public class MatchmakingProperties {

    /** Maximum time a request remains eligible before it is expired. */
    @NotNull(message = "The matchmaking timeout is required.")
    private Duration timeout = Duration.ofSeconds(120);

    /** Delay between two scheduler cycles. */
    @NotNull(message = "The scheduler delay is required.")
    private Duration schedulerDelay = Duration.ofSeconds(1);

    /** MMR assigned to a player the first time a rating row is created. */
    @Min(value = 0, message = "The initial MMR cannot be negative.")
    private int initialMmr = 1000;

    /** Elo adjustment factor applied after a completed match. */
    @Min(value = 1, message = "The K-factor must be greater than zero.")
    private int kFactor = 32;

    /** Ordered MMR windows selected according to the time already spent in the queue. */
    @Valid
    @NotEmpty(message = "At least one expansion threshold must be configured.")
    private List<Expansion> expansion = List.of(
            expansion(Duration.ZERO, 50, false),
            expansion(Duration.ofSeconds(10), 100, false),
            expansion(Duration.ofSeconds(20), 200, false),
            expansion(Duration.ofSeconds(40), 300, false),
            expansion(Duration.ofSeconds(60), 500, false),
            expansion(Duration.ofSeconds(90), null, true)
    );

    /**
     * Validates constraints involving multiple configuration properties.
     */
    @AssertTrue(message = "Thresholds must start at 0, be strictly ordered, and occur before the timeout.")
    public boolean isConfigurationValid() {
        // The first threshold defines the initial queue policy; later thresholds must widen it
        // strictly before the request timeout so every valid request has a final policy.
        if (timeout == null || timeout.isZero() || timeout.isNegative()
                || schedulerDelay == null || schedulerDelay.isZero() || schedulerDelay.isNegative()
                || expansion == null || expansion.isEmpty()) {
            return false;
        }

        Duration previous = null;
        for (Expansion threshold : expansion) {
            if (threshold == null || threshold.getAfter() == null
                    || threshold.getAfter().isNegative()
                    || !threshold.getAfter().minus(timeout).isNegative()) {
                return false;
            }
            if (previous == null && !Duration.ZERO.equals(threshold.getAfter())) {
                return false;
            }
            if (previous != null && !threshold.getAfter().minus(previous).isPositive()) {
                return false;
            }
            previous = threshold.getAfter();
        }

        return true;
    }

    private static Expansion expansion(Duration after, Integer maxDifference, boolean unlimited) {
        Expansion expansion = new Expansion();
        expansion.setAfter(after);
        expansion.setMaxDifference(maxDifference);
        expansion.setUnlimited(unlimited);
        return expansion;
    }

    /**
     * Defines an MMR threshold that applies after a given waiting time.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Expansion {

        /** Time spent in the queue after which this threshold becomes active. */
        @NotNull(message = "The threshold activation time is required.")
        private Duration after;

        /** Maximum absolute MMR difference, unless {@link #unlimited} is true. */
        @Min(value = 0, message = "The maximum MMR difference cannot be negative.")
        private Integer maxDifference;

        /** Whether the threshold accepts every MMR difference. */
        private boolean unlimited;

        /**
         * A threshold is valid when it specifies a maximum difference or explicitly
         * declares that it is unlimited, but not both.
         */
        @AssertTrue(message = "Each threshold must define a maximum difference or be unlimited.")
        public boolean isValid() {
            return unlimited ? maxDifference == null : maxDifference != null;
        }
    }
}
