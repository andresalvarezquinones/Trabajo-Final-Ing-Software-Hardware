package com.iot.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Placeholder strategy for SMS alarm notifications.
 *
 * <p>Always registered as a bean. The active channel is resolved at runtime from {@code
 * notification_config} via {@link NotificationService}. Logs the notification as a warning since no
 * SMS provider (Twilio, etc.) is configured yet. Replace the log call with the actual SMS API when
 * the provider is available.
 */
@Service
public class SmsNotificationStrategy implements NotificationStrategy {

  private static final Logger log = LoggerFactory.getLogger(SmsNotificationStrategy.class);

  @Override
  public void sendAlarmNotification(AlarmDetails details) {
    log.warn(
        "[ALARM][SMS] Would send SMS to admin — method: {}, cause: {}, timestamp: {}",
        details.method(),
        details.cause(),
        details.timestamp());
  }

  @Override
  public String channel() {
    return "SMS";
  }
}
