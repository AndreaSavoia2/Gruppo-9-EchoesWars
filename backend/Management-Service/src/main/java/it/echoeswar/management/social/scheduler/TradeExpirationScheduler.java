package it.echoeswar.management.social.scheduler;

import it.echoeswar.management.social.service.TradeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically releases reservations held by overdue trade proposals. */
@Component
@RequiredArgsConstructor
@Slf4j
public class TradeExpirationScheduler {

    private final TradeService tradeService;

    @Scheduled(fixedDelayString = "${trading.expiration-scheduler-delay}")
    public void expirePendingTrades() {
        try {
            tradeService.expirePendingTrades();
        } catch (RuntimeException exception) {
            // A transient database error must not disable later expiry cycles.
            log.error("Error while expiring pending trade proposals", exception);
        }
    }
}
