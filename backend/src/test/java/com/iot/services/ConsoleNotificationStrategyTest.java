package com.iot.services;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleNotificationStrategyTest {

  private final ConsoleNotificationStrategy strategy = new ConsoleNotificationStrategy();

  @Test
  void sendAlarmNotification_logsWithoutError() {
    var details = new AlarmDetails(1, "PIN", "BLOCKED", Instant.now());

    assertDoesNotThrow(() -> strategy.sendAlarmNotification(details));
  }

  @Test
  void sendAlarmNotification_acceptsAllCauses() {
    assertDoesNotThrow(
        () ->
            strategy.sendAlarmNotification(
                new AlarmDetails(1, "RFID", "DOOR_FORCED", Instant.now())));
    assertDoesNotThrow(
        () ->
            strategy.sendAlarmNotification(
                new AlarmDetails(1, "IR", "IR_INTRUSION", Instant.now())));
  }
}
