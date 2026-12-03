package it.echoeswar.management.mail;

import it.echoeswar.management.user.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.time.Duration;

/**
 * Generates bilingual HTML content for EchoesWar account emails.
 *
 * <p>Recipient names and links are HTML-escaped before interpolation. This component creates
 * {@link Mail} objects through {@link MailService}; it does not send them.
 * Both languages remain visible, including in clients that do not support local anchors.</p>
 */
@Component
public class MailToSend {

    /** Creates messages with the configured sender address. */
    private final MailService mailService;
    private final String imageBaseUrl;
    private final Duration verificationTtl;
    private final Duration passwordResetTtl;

    public MailToSend(MailService mailService,
            @Value("${storage.s3.public-base-url}") String publicBaseUrl,
            @Value("${app.mail.verification-token-ttl}") Duration verificationTtl,
            @Value("${app.mail.password-reset-token-ttl}") Duration passwordResetTtl) {
        this.mailService = mailService;
        this.imageBaseUrl = Objects.requireNonNull(publicBaseUrl).replaceAll("/+$", "") + "/images/email/";
        this.verificationTtl = verificationTtl;
        this.passwordResetTtl = passwordResetTtl;
    }

    /**
     * Creates a password-reset message with a link supplied by the caller.
     *
     * @param user account receiving the message
     * @param resetUrl absolute password-reset link
     * @return message ready to be sent
     */
    public Mail writePasswordResetEmail(User user, String resetUrl) {
        Objects.requireNonNull(user, "user must not be null");
        Objects.requireNonNull(resetUrl, "resetUrl must not be null");
        String italian = renderSection("it", "Italiano", "Ciao ", user.getUsername(), resetUrl, "#a74b52",
                "Una nuova alba ti attende", "Reimposta la tua password",
                "Abbiamo ricevuto una richiesta per reimpostare la password del tuo account EchoesWar. Usa il pulsante qui sotto per continuare.",
                "Reimposta la password",
                "Il link è valido per " + validity(passwordResetTtl, "ora", "ore", "minuto", "minuti")
                        + ". Se non hai richiesto la reimpostazione, puoi ignorare questa email: la tua password resterà invariata.",
                "Proteggi il tuo account, domina il destino");
        String english = renderSection("en", "English", "Hello ", user.getUsername(), resetUrl, "#a74b52",
                "A new dawn awaits", "Reset your password",
                "We received a request to reset the password for your EchoesWar account. Use the button below to continue.",
                "Reset password",
                "This link is valid for " + validity(passwordResetTtl, "hour", "hours", "minute", "minutes")
                        + ". If you did not request a reset, you can ignore this email; your password will remain unchanged.",
                "Protect your account, shape your destiny");
        return mailService.createMail(user,
                "EchoesWar - Reimposta la password / Reset your password",
                render("sfondo_scie", italian, english));
    }

    /**
     * Creates the email-verification message sent after registration or a resend request.
     *
     * <p>The link contains the raw, single-use token. The caller must arrange for delivery
     * only after the token's transaction has committed.</p>
     *
     * @param user pending account receiving the message
     * @param verificationUrl absolute URL of the verification endpoint with its token
     * @return message ready to be sent
     */
    public Mail writeConfirmEmail(User user, String verificationUrl) {
        Objects.requireNonNull(user, "user must not be null");
        Objects.requireNonNull(verificationUrl, "verificationUrl must not be null");
        String italian = renderSection("it", "Italiano", "Ciao ", user.getUsername(), verificationUrl, "#b7832d",
                "Il tuo viaggio sta per iniziare", "Conferma il tuo indirizzo email",
                "Grazie per esserti registrato a EchoesWar. Conferma il tuo indirizzo email per attivare l’account e unirti alla battaglia.",
                "Conferma email",
                "Il link è valido per " + validity(verificationTtl, "ora", "ore", "minuto", "minuti")
                        + ". Se non hai creato un account EchoesWar, puoi ignorare questa email.",
                "Le fazioni attendono il tuo ritorno");
        String english = renderSection("en", "English", "Hello ", user.getUsername(), verificationUrl, "#b7832d",
                "Your journey is about to begin", "Confirm your email address",
                "Thank you for joining EchoesWar. Confirm your email address to activate your account and enter the battle.",
                "Confirm email",
                "This link is valid for " + validity(verificationTtl, "hour", "hours", "minute", "minutes")
                        + ". If you did not create an EchoesWar account, you can ignore this email.",
                "The factions await your return");
        return mailService.createMail(user,
                "EchoesWar - Conferma email / Confirm your email",
                render("sfondo_cerchio", italian, english));
    }

    /** Wraps both language sections in one document, preserving shared responsive styles. */
    private String render(String backgroundName, String italian, String english) {
        String background = imageBaseUrl + backgroundName + "_desktop.webp";
        String mobileBackground = imageBaseUrl + backgroundName + "_mobile.webp";
        return """
                <!doctype html>
                <html lang="it">
                <head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
                <style>@media screen and (max-width:600px) {
                  .email-hero { background-image:url('%s') !important; }
                  .email-content { padding:22px 18px 30px !important; }
                  .email-panel { padding:30px 22px !important; }
                  .email-title { font-size:27px !important; }
                }</style></head>
                <body style="margin:0;padding:0;background:#cce8f8;color:#263a59;font-family:Georgia,'Times New Roman',serif;">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="border-collapse:collapse;background:#cce8f8;"><tr><td align="center">
                  <table role="presentation" width="620" cellpadding="0" cellspacing="0" style="border-collapse:collapse;width:100%%;max-width:620px;">
                    <tr><td class="email-hero" align="center" background="%s" style="background:#cce8f8 url('%s') center top / cover no-repeat;">
                      <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding:26px 20px 10px;"><img src="%s" width="270" alt="EchoesWar" style="display:block;border:0;width:100%%;max-width:270px;height:auto;"></td></tr>
                        <tr><td align="center" style="padding:12px 20px;font-size:15px;line-height:1.6;">
                          <a href="#it" lang="it" style="color:#263a59;">Italiano</a> &nbsp;|&nbsp;
                          <a href="#en" lang="en" style="color:#263a59;">English</a>
                          <p lang="en" style="margin:8px 0 0;font-size:12px;color:#58708c;">English version below.</p>
                        </td></tr>
                        %s
                        %s
                      </table>
                    </td></tr>
                  </table>
                </td></tr></table>
                </body></html>
                """.formatted(escapeHtml(mobileBackground), escapeHtml(background), escapeHtml(background),
                escapeHtml(imageBaseUrl + "echoeswar_scritta_desktop.webp"), italian, english);
    }

    private String renderSection(String language, String languageLabel, String greeting, String username,
            String actionUrl, String accent, String eyebrow, String heading, String message,
            String action, String note, String footer) {
        return """
                        <tr><td lang="%s" class="email-content" style="padding:32px 54px 38px;">
                          <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="border-collapse:collapse;background:#fffdf4;border:1px solid #e6c982;">
                            <tr><td class="email-panel" align="center" style="padding:34px 28px 30px;">
                              <a id="%s" name="%s" style="color:#58708c;font-size:13px;">%s</a>
                              <img src="%s" width="112" alt="EchoesWar" style="display:block;border:0;width:112px;height:auto;margin:0 auto 10px;">
                              <div style="font-size:12px;letter-spacing:3px;text-transform:uppercase;color:#9b681c;">%s</div>
                              <h1 class="email-title" style="margin:14px 0 12px;font-size:32px;line-height:1.15;color:#263a59;">%s</h1>
                              <p style="margin:0 0 14px;font-size:16px;line-height:1.6;">%s%s,</p>
                              <p style="margin:0 0 22px;font-size:16px;line-height:1.6;">%s</p>
                              <table role="presentation" cellpadding="0" cellspacing="0" style="border-collapse:collapse;margin:0 auto 22px;"><tr><td bgcolor="%s" style="background:%s;">
                                <a href="%s" style="display:inline-block;padding:14px 28px;color:#fffdf4;text-decoration:none;font-size:15px;font-weight:bold;">%s</a>
                              </td></tr></table>
                              <p style="margin:0;color:#66748b;font-size:12px;line-height:1.55;">%s</p>
                            </td></tr>
                          </table>
                        </td></tr>
                        <tr><td lang="%s" align="center" style="padding:18px 30px 28px;color:#58708c;font-size:12px;">EchoesWar · %s</td></tr>
                """.formatted(escapeHtml(language), escapeHtml(language), escapeHtml(language), escapeHtml(languageLabel),
                escapeHtml(imageBaseUrl + "logo_EchoesWar_Desktop_400x400.webp"), escapeHtml(eyebrow),
                escapeHtml(heading), escapeHtml(greeting), escapeHtml(username), escapeHtml(message),
                escapeHtml(accent), escapeHtml(accent), escapeHtml(actionUrl), escapeHtml(action), escapeHtml(note),
                escapeHtml(language), escapeHtml(footer));
    }

    private String validity(Duration duration, String hour, String hours, String minute, String minutes) {
        long totalMinutes = duration.toMinutes();
        if (totalMinutes > 0 && totalMinutes % 60 == 0) {
            long totalHours = totalMinutes / 60;
            return totalHours + " " + (totalHours == 1 ? hour : hours);
        }
        return totalMinutes + " " + (totalMinutes == 1 ? minute : minutes);
    }

    /** Escapes text used in both HTML content and quoted link attributes. */
    private String escapeHtml(String value) {
        return Objects.requireNonNull(value, "HTML value must not be null")
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
