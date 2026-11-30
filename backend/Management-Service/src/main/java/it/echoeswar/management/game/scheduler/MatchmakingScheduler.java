package it.echoeswar.management.game.scheduler;

import it.echoeswar.management.game.service.MatchmakingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically triggers a short matchmaking queue processing cycle.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MatchmakingScheduler {

    private final MatchmakingService matchmakingService;

    @Scheduled(fixedDelayString = "${game.matchmaking.scheduler-delay}")
    public void processQueue() {
        try {
            matchmakingService.processQueue();
        } catch (RuntimeException exception) {
            // A transient error must not stop subsequent scheduled executions.
            log.error("Error during matchmaking cycle", exception);
        }
    }
}
