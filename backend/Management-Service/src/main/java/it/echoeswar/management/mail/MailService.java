package it.echoeswar.management.mail;

import it.echoeswar.management.user.entity.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Service responsible for creating and sending email messages.
 * <p>
 * Uses Spring's {@link JavaMailSender} to send HTML emails asynchronously and
 * centralizes the configured sender address used by the application.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {

    /** Spring mail sender used to create and send MIME messages. */
    private final JavaMailSender javaMailSender;

    /** Configured sender email address. */
    @Value("${app.mail.from}")
    private String from;

    /**
     * Sends an HTML email asynchronously.
     *
     * @param mail the email message to send
     */
    @Async
    public void sendMail(Mail mail) {
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();

        try {
            MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage, false);
            mimeMessageHelper.setFrom(from);
            mimeMessageHelper.setTo(mail.getMailTo());
            mimeMessageHelper.setSubject(mail.getMailSubject());
            mimeMessageHelper.setText(mail.getMailContent(), true);

            javaMailSender.send(mimeMessage);

        } catch (MessagingException e) {
            log.error("An error occurred sending the email: " + e.getMessage());
        }
    }


    /**
     * Creates a mail object addressed to a user.
     *
     * @param user the recipient user
     * @param subject the email subject
     * @param content the HTML email body
     * @return the mail object ready to be sent
     */
    public Mail createMail(User user, String subject, String content) {
        Mail mail = new Mail();
        mail.setMailFrom(from);
        mail.setMailTo(user.getEmail());
        mail.setMailSubject(subject);
        mail.setMailContent(content);
        return mail;
    }
}
