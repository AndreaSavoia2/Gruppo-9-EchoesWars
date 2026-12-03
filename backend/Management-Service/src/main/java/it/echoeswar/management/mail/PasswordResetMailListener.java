package it.echoeswar.management.mail;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Dispatches password reset emails after their token transactions commit. */
@Component
@RequiredArgsConstructor
public class PasswordResetMailListener {

    private final MailService mailService;

    /**
     * Queues the prepared email for asynchronous SMTP delivery after commit.
     *
     * @param event message prepared when a password reset token was issued
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(PasswordResetMailEvent event) {
        mailService.sendMail(event.mail());
    }
}
