package com.smas.backend;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.MetricType;
import com.smas.backend.model.Server;
import com.smas.backend.service.EmailNotificationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class EmailNotificationServiceTest {

    @SuppressWarnings("unchecked")
    private ObjectProvider<JavaMailSender> providerFor(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }

    @Test
    void sendsFormattedEmailForCriticalAlertWhenEnabled() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailNotificationService service = new EmailNotificationService(
                providerFor(mailSender), true, "alerts@smas.local", "admin@smas.local");

        Server server = new Server("SERVER-01", "srv01.local", "10.0.0.1");
        Alert alert = new Alert(server, MetricType.CPU, 94.0, 80.0, AlertSeverity.CRITICAL, "High CPU");

        service.sendCriticalAlert(alert);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertEquals("alerts@smas.local", sent.getFrom());
        assertEquals("admin@smas.local", sent.getTo()[0]);
        assertTrue(sent.getSubject().contains("SERVER-01"));
        assertTrue(sent.getText().contains("Server: SERVER-01"));
        assertTrue(sent.getText().contains("Metric: CPU"));
        assertTrue(sent.getText().contains("Current: 94.00%"));
        assertTrue(sent.getText().contains("Threshold: 80.00%"));
        assertTrue(sent.getText().contains("Severity: CRITICAL"));
    }

    @Test
    void skipsSendingWhenDisabledOrWarningAndSwallowsSmtpFailures() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        Server server = new Server("SERVER-01", "srv01.local", "10.0.0.1");

        EmailNotificationService disabledService = new EmailNotificationService(
                providerFor(mailSender), false, "alerts@smas.local", "admin@smas.local");
        Alert critical = new Alert(server, MetricType.CPU, 94.0, 80.0, AlertSeverity.CRITICAL, "High CPU");
        disabledService.sendCriticalAlert(critical);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        EmailNotificationService enabledService = new EmailNotificationService(
                providerFor(mailSender), true, "alerts@smas.local", "admin@smas.local");
        Alert warning = new Alert(server, MetricType.CPU, 82.0, 80.0, AlertSeverity.WARNING, "Warm CPU");
        enabledService.sendCriticalAlert(warning);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));
        assertDoesNotThrow(() -> enabledService.sendCriticalAlert(critical));
    }
}
