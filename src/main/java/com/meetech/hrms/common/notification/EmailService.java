package com.meetech.hrms.common.notification;

import java.util.Map;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import com.meetech.hrms.common.config.HrmsProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Sends HTML emails rendered from Thymeleaf templates in {@code templates/email/}.
 * Callers run it after commit and asynchronously, so a mail outage never rolls back business data.
 * Failures are logged (recipient id only) – the email queue / retries come with notifications (Step 5).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final ITemplateEngine templateEngine;
    private final HrmsProperties properties;

    /**
     * @param to        recipient address
     * @param subject   subject line
     * @param template  template name under templates/email, e.g. "password-reset"
     * @param variables values used by the template
     * @return true if the mail server accepted the message
     */
    public boolean send(String to, String subject, String template, Map<String, Object> variables) {
        Context context = new Context();
        context.setVariables(variables);
        context.setVariable("appUrl", properties.baseUrl());
        String html = templateEngine.process("email/" + template, context);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(properties.mail().from());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Email sent: template={}", template);
            return true;
        } catch (MailException | MessagingException ex) {
            log.error("Email sending failed: template={}", template, ex);
            return false;
        }
    }
}
