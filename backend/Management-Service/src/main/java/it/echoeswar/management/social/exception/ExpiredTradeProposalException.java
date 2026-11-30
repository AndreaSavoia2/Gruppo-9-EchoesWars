package it.echoeswar.management.social.exception;

import it.echoeswar.management.common.exception.ResourceConflictException;

/**
 * Signals that a request encountered a proposal whose expiry transition has just been persisted.
 *
 * <p>The trade service excludes this exception from transaction rollback so the reservation release
 * and {@code EXPIRED} state are durable even though the caller receives HTTP 409.</p>
 */
public class ExpiredTradeProposalException extends ResourceConflictException {

    public ExpiredTradeProposalException() {
        super("The trade proposal has expired.");
    }
}
