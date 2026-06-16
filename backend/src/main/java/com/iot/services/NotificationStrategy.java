package com.iot.services;

/**
 * Strategy interface for alarm notification channels.
 *
 * <p>Each concrete strategy implements a different delivery mechanism (console, email, etc.) and is
 * selected via the {@code notification.strategy} property.
 *
 * @see ConsoleNotificationStrategy
 * @see EmailNotificationStrategy
 * @see NotificationService
 */
public interface NotificationStrategy {

  /** Delivers an alarm notification through the concrete channel. */
  void sendAlarmNotification(AlarmDetails details);

  /** Returns the channel name for this strategy (e.g. CONSOLE, EMAIL, SMS). */
  String channel();
}
