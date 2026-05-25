package org.compedia.email;

import io.github.cdimascio.dotenv.Dotenv;
import org.compedia.email.services.EmailService;
import org.compedia.email.services.utils.MailMessages;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;


@ActiveProfiles("test")
class EmailServiceTest {

    @Test
    void shouldSendRealEmail() {
        Dotenv dotenv = Dotenv.load();

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost("ssl0.ovh.net");
        sender.setPort(587);
        sender.setUsername("noreply@compedia.pl");
        sender.setPassword(dotenv.get("EMAIL_PASSWORD"));

        EmailService emailService = new EmailService(sender);

        assertDoesNotThrow(() ->
            emailService.sendEmail(
                "mikiflor24@gmail.com",
                "Test Email",
                MailMessages.changePassword("Test", "http://localhost:8080")
            )
        );
    }

}
