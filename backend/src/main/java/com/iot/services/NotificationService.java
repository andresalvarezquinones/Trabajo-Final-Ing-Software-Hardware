package com.iot.services;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iot.models.entities.NotificationConfig;
import com.iot.models.entities.NotificationLog;
import com.iot.models.enums.NotificationChannel;
import com.iot.models.enums.NotificationStatus;
import com.iot.repositories.NotificationConfigRepository;
import com.iot.repositories.NotificationLogRepository;

import lombok.RequiredArgsConstructor;

/**
 * Context for alarm notification dispatching.
 *
 * <p>On every {@link #notifyAlarm(AlarmDetails)} call, reads the active strategy from {@link
 * NotificationConfigRepository} (DB singleton row), then delegates the actual delivery to the
 * matching {@link NotificationStrategy}. After delegation, persists a {@link NotificationLog} so
 * the frontend can display delivery history.
 *
 * <p>The admin can change the active channel at runtime via {@code PUT
 * /api/admin/notification-strategy} — no backend restart required because the strategy is resolved
 * on every call.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

  private final List<NotificationStrategy> strategies;
  private final NotificationLogRepository notificationLogRepository;
  private final NotificationConfigRepository notificationConfigRepository;

  private Map<String, NotificationStrategy> strategyMap;

  @PostConstruct
  void init() {
    strategyMap =
        strategies.stream()
            .collect(Collectors.toMap(NotificationStrategy::channel, Function.identity()));
  }

  /**
   * Dispatches an alarm notification through the currently active strategy and persists the log.
   */
  @Transactional
  public void notifyAlarm(AlarmDetails details) {
    NotificationConfig config = getConfig();

    NotificationStrategy strategy = strategyMap.get(config.getStrategy());
    if (strategy == null) {
      strategy = strategyMap.get("CONSOLE");
    }

    try {
      strategy.sendAlarmNotification(details);
      saveLog(details.alarmEventId(), strategy.channel(), NotificationStatus.DELIVERED, null);
    } catch (Exception e) {
      saveLog(
          details.alarmEventId(), strategy.channel(), NotificationStatus.FAILED, e.getMessage());
    }
  }

  private NotificationConfig getConfig() {
    return notificationConfigRepository
        .findById(1)
        .orElseGet(
            () ->
                notificationConfigRepository.save(
                    NotificationConfig.builder().strategy("CONSOLE").build()));
  }

  private void saveLog(
      Integer alarmEventId, String channel, NotificationStatus status, String errorMessage) {
    NotificationLog log =
        NotificationLog.builder()
            .alarmEventId(alarmEventId)
            .channel(NotificationChannel.valueOf(channel))
            .status(status)
            .errorMessage(errorMessage)
            .build();
    notificationLogRepository.save(log);
  }
}
