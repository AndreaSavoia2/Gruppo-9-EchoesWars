package it.echoeswar.management.mail;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Dispatches a verification email once its account transaction commits.
 *
 * <p>{@link MailService#sendMail(Mail)} performs the actual SMTP send asynchronously.</p>
 */
@Component
@RequiredArgsConstructor
public class EmailVerificationMailListener {

    private final MailService mailService;

    /**
     * Queues the prepared email after the user and token have been committed.
     *
     * @param event message prepared during registration or verification-link resend
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(EmailVerificationMailEvent event) {
        mailService.sendMail(event.mail());
    }
}
