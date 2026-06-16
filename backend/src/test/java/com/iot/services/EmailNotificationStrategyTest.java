package com.iot.services;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmailNotificationStrategyTest {

  private final EmailNotificationStrategy strategy = new EmailNotificationStrategy();

  @Test
  void sendAlarmNotification_logsWithoutError() {
    var details = new AlarmDetails(1, "PIN", "BLOCKED", Instant.now());

    assertDoesNotThrow(() -> strategy.sendAlarmNotification(details));
  }
}
