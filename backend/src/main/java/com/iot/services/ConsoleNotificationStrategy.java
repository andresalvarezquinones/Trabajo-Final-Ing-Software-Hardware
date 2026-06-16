package com.iot.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Logs alarm notifications to the application log via SLF4J.
 *
 * <p>Activated by default. The active channel is resolved at runtime from {@code
 * notification_config} via {@link NotificationService}.
 */
@Service
public class ConsoleNotificationStrategy implements NotificationStrategy {

  private static final Logger log = LoggerFactory.getLogger(ConsoleNotificationStrategy.class);

  @Override
  public void sendAlarmNotification(AlarmDetails details) {
    log.warn(
        "[ALARM] {} — cause: {} — timestamp: {}",
        details.method(),
        details.cause(),
        details.timestamp());
  }

  @Override
  public String channel() {
    return "CONSOLE";
  }
}
