package com.iot.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Placeholder strategy for email alarm notifications.
 *
 * <p>Always registered as a bean. The active channel is resolved at runtime from {@code
 * notification_config} via {@link NotificationService}. Logs the notification as a warning since no
 * SMTP infrastructure is guaranteed. Replace with {@link
 * org.springframework.mail.javamail.JavaMailSender} when mail is configured.
 */
@Service
public class EmailNotificationStrategy implements NotificationStrategy {

  private static final Logger log = LoggerFactory.getLogger(EmailNotificationStrategy.class);

  @Override
  public void sendAlarmNotification(AlarmDetails details) {
    log.warn(
        "[ALARM][EMAIL] Would send email to admin — method: {}, cause: {}, timestamp: {}",
        details.method(),
        details.cause(),
        details.timestamp());
  }

  @Override
  public String channel() {
    return "EMAIL";
  }
}
