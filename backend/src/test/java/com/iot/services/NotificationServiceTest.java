package com.iot.services;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.entities.NotificationConfig;
import com.iot.repositories.NotificationConfigRepository;
import com.iot.repositories.NotificationLogRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

  @Mock private NotificationStrategy consoleStrategy;
  @Mock private NotificationStrategy emailStrategy;
  @Mock private NotificationLogRepository notificationLogRepository;
  @Mock private NotificationConfigRepository notificationConfigRepository;

  private NotificationService notificationService;

  @BeforeEach
  void setUp() {
    when(consoleStrategy.channel()).thenReturn("CONSOLE");
    when(emailStrategy.channel()).thenReturn("EMAIL");
    var strategies = List.of(consoleStrategy, emailStrategy);
    notificationService =
        new NotificationService(
            strategies, notificationLogRepository, notificationConfigRepository);
    notificationService.init();
  }

  @Test
  void notifyAlarm_usesStrategyFromConfig() {
    var details = new AlarmDetails(1, "PIN", "BLOCKED", Instant.now());
    var config = NotificationConfig.builder().id(1).strategy("CONSOLE").build();
    when(notificationConfigRepository.findById(1)).thenReturn(Optional.of(config));

    notificationService.notifyAlarm(details);

    verify(consoleStrategy).sendAlarmNotification(details);
  }

  @Test
  void notifyAlarm_resolvesDifferentStrategy() {
    var details = new AlarmDetails(2, "IR", "IR_INTRUSION", Instant.now());
    var config = NotificationConfig.builder().id(1).strategy("EMAIL").build();
    when(notificationConfigRepository.findById(1)).thenReturn(Optional.of(config));

    notificationService.notifyAlarm(details);

    verify(emailStrategy).sendAlarmNotification(details);
  }

  @Test
  void notifyAlarm_fallsBackToConsoleWhenConfigNotFound() {
    var details = new AlarmDetails(3, "RFID", "DOOR_FORCED", Instant.now());
    when(notificationConfigRepository.findById(1)).thenReturn(Optional.empty());
    when(notificationConfigRepository.save(any(NotificationConfig.class)))
        .thenReturn(NotificationConfig.builder().id(1).strategy("CONSOLE").build());

    notificationService.notifyAlarm(details);

    verify(consoleStrategy).sendAlarmNotification(details);
  }
}
