package it.echoeswar.management.mail;

/**
 * Carries a prepared password reset email to the mail listener.
 *
 * <p>The event is published while the reset token is being stored. Delivery is deferred until
 * the transaction commits so a link is never sent for a token that failed to persist.</p>
 *
 * @param mail complete message containing the recipient and password reset link
 */
public record PasswordResetMailEvent(Mail mail) {
}
