package com.iot.services;

import java.time.Instant;

import com.iot.models.entities.NotificationLog;
import com.iot.models.enums.NotificationChannel;
import com.iot.models.enums.NotificationStatus;

public record NotificationLogResponse(
    Integer id,
    Integer alarmEventId,
    NotificationChannel channel,
    NotificationStatus status,
    Instant sentAt,
    String errorMessage) {

  public static NotificationLogResponse fromEntity(NotificationLog log) {
    return new NotificationLogResponse(
        log.getId(),
        log.getAlarmEventId(),
        log.getChannel(),
        log.getStatus(),
        log.getSentAt(),
        log.getErrorMessage());
  }
}
