package it.echoeswar.management.mail;

/**
 * Carries a prepared verification email from token issuance or resend to the mail listener.
 *
 * <p>The event is published within the account transaction. Its listener runs after a
 * successful commit, so the link is not sent for an account or token that failed to persist.</p>
 *
 * @param mail complete message containing the recipient and verification link
 */
public record EmailVerificationMailEvent(Mail mail) {
}
