package org.compedia.email;

import io.github.cdimascio.dotenv.Dotenv;
import org.compedia.email.services.EmailService;
import org.compedia.email.utils.utils.MailMessages;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;


@ActiveProfiles("test")
class EmailServiceTest {

    @Test
    @Disabled("This test sends a real email. Enable it only for manual testing.")
    void shouldSendRealEmail() {
        Dotenv dotenv = Dotenv.load();

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost("ssl0.ovh.net");
        sender.setPort(587);
        sender.setUsername("noreply@compedia.pl");
        sender.setPassword(dotenv.get("EMAIL_PASSWORD"));

        EmailService emailService = new EmailService(sender, "noreply@compedia.pl");

        assertDoesNotThrow(() ->
            emailService.sendEmail(
                dotenv.get("TEST_EMAIL"),
                "Test Email",
                MailMessages.changePassword("Test", "http://localhost:8080")
            )
        );
    }

}
