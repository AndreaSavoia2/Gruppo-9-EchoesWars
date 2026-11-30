package it.echoeswar.management.game.matchmaking;

import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.MatchmakingRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.OptionalInt;

/**
 * Determines reciprocal MMR compatibility according to time spent in the queue.
 */
@Component
@RequiredArgsConstructor
public class ProgressiveMatchmakingPolicy {

    private final MatchmakingProperties properties;

    /**
     * Verifies that both players' thresholds allow the MMR difference.
     *
     * @param first the first request to compare
     * @param second the second request to compare
     * @param now the evaluation time shared by both requests
     * @return {@code true} only if the two players are reciprocally compatible
     */
    public boolean areReciprocallyCompatible(
            MatchmakingRequest first,
            MatchmakingRequest second,
            LocalDateTime now
    ) {
        int difference = Math.abs(first.getMmrAtEnqueue() - second.getMmrAtEnqueue());

        return allowsDifference(difference, waitedSince(first.getCreatedAt(), now))
                && allowsDifference(difference, waitedSince(second.getCreatedAt(), now));
    }

    /**
     * Returns the MMR limit currently in effect for a request; an absent value means unlimited.
     */
    public OptionalInt maximumDifference(LocalDateTime createdAt, LocalDateTime now) {
        return maximumDifferenceFor(waitedSince(createdAt, now));
    }

    private boolean allowsDifference(int difference, Duration waited) {
        OptionalInt maximumDifference = maximumDifferenceFor(waited);
        return maximumDifference.isEmpty() || difference <= maximumDifference.getAsInt();
    }

    private OptionalInt maximumDifferenceFor(Duration waited) {
        MatchmakingProperties.Expansion selectedThreshold = properties.getExpansion().getFirst();

        for (MatchmakingProperties.Expansion threshold : properties.getExpansion()) {
            if (threshold.getAfter().compareTo(waited) > 0) {
                break;
            }
            selectedThreshold = threshold;
        }

        return selectedThreshold.isUnlimited()
                ? OptionalInt.empty()
                : OptionalInt.of(selectedThreshold.getMaxDifference());
    }

    private Duration waitedSince(LocalDateTime createdAt, LocalDateTime now) {
        if (createdAt == null || now == null || now.isBefore(createdAt)) {
            return Duration.ZERO;
        }
        return Duration.between(createdAt, now);
    }
}
