package it.echoeswar.management.mail;

import lombok.*;

/**
 * Represents an email message to be sent by the application.
 * <p>
 * Stores sender, recipient, subject, and HTML content used by the mail service.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mail {

    /** Sender email address. */
    private String mailFrom;

    /** Recipient email address. */
    private String mailTo;

    /** Email subject. */
    private String mailSubject;

    /** Email HTML body content. */
    private String mailContent;
}
