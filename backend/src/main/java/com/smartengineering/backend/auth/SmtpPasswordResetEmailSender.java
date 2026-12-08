package com.smartengineering.backend.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class SmtpPasswordResetEmailSender
        implements PasswordResetEmailSender {

    private final Environment environment;

    public SmtpPasswordResetEmailSender(Environment environment) {
        this.environment = environment;
    }

    @Override
    public String configurationProblem() {
        return settings().problem();
    }

    @Override
    public void sendPasswordResetCode(String email, String code) {
        MailSettings settings = settings();
        if (settings.problem() != null) {
            throw new IllegalStateException(settings.problem());
        }

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(settings.host());
        sender.setPort(settings.port());
        sender.setUsername(settings.username());
        sender.setPassword(settings.password());
        Properties mailProperties = sender.getJavaMailProperties();
        mailProperties.put("mail.smtp.auth", "true");
        mailProperties.put("mail.smtp.starttls.enable", "true");
        mailProperties.put("mail.smtp.starttls.required", "true");
        mailProperties.put("mail.smtp.connectiontimeout", "10000");
        mailProperties.put("mail.smtp.timeout", "10000");
        mailProperties.put("mail.smtp.writetimeout", "10000");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(settings.from());
        message.setTo(email);
        message.setSubject("Pathfinder password reset code");
        message.setText(
                "Your Pathfinder password reset code is "
                        + code
                        + ". It expires in 15 minutes.");
        sender.send(message);
    }

    private MailSettings settings() {
        String host = environment.getProperty("MAIL_HOST");
        String portValue = environment.getProperty("MAIL_PORT");
        String username = environment.getProperty("MAIL_USERNAME");
        String password = environment.getProperty("MAIL_PASSWORD");
        String from = environment.getProperty("MAIL_FROM");
        List<String> missing = new ArrayList<>();
        if (isBlank(host)) {
            missing.add("MAIL_HOST");
        }
        if (isBlank(portValue)) {
            missing.add("MAIL_PORT");
        }
        if (isBlank(username)) {
            missing.add("MAIL_USERNAME");
        }
        if (isBlank(password)) {
            missing.add("MAIL_PASSWORD");
        }
        if (isBlank(from)) {
            missing.add("MAIL_FROM");
        }
        if (!missing.isEmpty()) {
            return new MailSettings(
                    null, 0, null, null, null,
                    "Missing required environment variables: "
                            + String.join(", ", missing));
        }

        int port;
        try {
            port = Integer.parseInt(portValue.trim());
        } catch (NumberFormatException exception) {
            return new MailSettings(
                    null, 0, null, null, null,
                    "MAIL_PORT must be a valid TCP port.");
        }
        if (port < 1 || port > 65535) {
            return new MailSettings(
                    null, 0, null, null, null,
                    "MAIL_PORT must be a valid TCP port.");
        }
        return new MailSettings(
                host.trim(),
                port,
                username,
                password,
                from.trim(),
                null);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record MailSettings(
            String host,
            int port,
            String username,
            String password,
            String from,
            String problem) {
    }
}
