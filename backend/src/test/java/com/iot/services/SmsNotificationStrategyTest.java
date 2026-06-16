package com.iot.services;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SmsNotificationStrategyTest {

  private final SmsNotificationStrategy strategy = new SmsNotificationStrategy();

  @Test
  void sendAlarmNotification_logsWithoutError() {
    var details = new AlarmDetails(1, "IR", "IR_INTRUSION", Instant.now());

    assertDoesNotThrow(() -> strategy.sendAlarmNotification(details));
  }
}
