package ru.otp.service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.otp.model.User;

import java.io.InputStream;
import java.util.Properties;

public final class EmailNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);
    private final boolean enabled;
    private final String username;
    private final String password;
    private final String fromEmail;
    private final Session session;

    public EmailNotificationService() {
        Properties config = loadConfig("email.properties");
        this.enabled = Boolean.parseBoolean(config.getProperty("email.enabled", "false"));
        this.username = config.getProperty("email.username");
        this.password = config.getProperty("email.password");
        this.fromEmail = config.getProperty("email.from");
        this.session = Session.getInstance(config, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
    }

    @Override
    public String channel() {
        return "EMAIL";
    }

    @Override
    public void send(User user, String code) {
        if (!enabled) {
            logger.info("Email is disabled. OTP for {} is {}", user.login(), code);
            return;
        }
        if (user.email() == null || user.email().isBlank()) {
            throw new IllegalArgumentException("User has no email");
        }
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(user.email()));
            message.setSubject("Your OTP Code");
            message.setText("Your verification code is: " + code);
            Transport.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to send email", e);
        }
    }

    static Properties loadConfig(String resource) {
        try (InputStream input = EmailNotificationService.class.getClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException(resource + " not found");
            }
            Properties props = new Properties();
            props.load(input);
            return props;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load " + resource, e);
        }
    }
}
