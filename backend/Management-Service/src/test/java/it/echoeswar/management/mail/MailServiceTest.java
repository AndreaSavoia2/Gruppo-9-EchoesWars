package it.echoeswar.management.mail;

import it.echoeswar.management.user.entity.User;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock
    private JavaMailSender javaMailSender;

    private MailService mailService;

    @BeforeEach
    void setUp() {
        mailService = new MailService(javaMailSender);
        ReflectionTestUtils.setField(mailService, "from", "no-reply@echoeswar.test");
    }

    @Test
    void createMailBuildsMessageAddressedToUser() {
        User user = User.builder()
                .email("player@echoeswar.test")
                .build();

        Mail mail = mailService.createMail(user, "Account update", "<p>Welcome</p>");

        assertEquals("no-reply@echoeswar.test", mail.getMailFrom());
        assertEquals("player@echoeswar.test", mail.getMailTo());
        assertEquals("Account update", mail.getMailSubject());
        assertEquals("<p>Welcome</p>", mail.getMailContent());
    }

    @Test
    void sendMailCreatesAndSendsHtmlMimeMessage() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        Mail mail = Mail.builder()
                .mailTo("player@echoeswar.test")
                .mailSubject("Email verification")
                .mailContent("<h1>Confirm</h1>")
                .build();

        mailService.sendMail(mail);

        ArgumentCaptor<MimeMessage> messageCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(messageCaptor.capture());
        MimeMessage sent = messageCaptor.getValue();

        assertEquals("Email verification", sent.getSubject());
        assertEquals("player@echoeswar.test", sent.getAllRecipients()[0].toString());
        assertEquals("no-reply@echoeswar.test", sent.getFrom()[0].toString());
        assertTrue(extractText(sent).contains("Confirm"));
    }

    private String extractText(Part part) throws Exception {
        Object content = part.getContent();
        if (content instanceof Multipart multipart) {
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                result.append(extractText(multipart.getBodyPart(i)));
            }
            return result.toString();
        }
        if (content instanceof String text) {
            return text;
        }
        return new String(part.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
}
