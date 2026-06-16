package com.iot.services;

import java.time.Instant;

import com.iot.models.entities.AlarmEvent;
import com.iot.models.enums.AlarmCause;

/**
 * DTO for a single alarm event in the {@code GET /api/alarms} response list.
 *
 * @param id Unique alarm identifier
 * @param cause Type of alarm (BRUTE_FORCE, DOOR_FORCED, IR_INTRUSION)
 * @param active Whether the alarm is still active
 * @param triggeredAt Server-side timestamp when the alarm was triggered
 * @param dismissedAt Timestamp when the alarm was dismissed (null if active)
 * @param dismissedBy Who dismissed the alarm (null while active)
 */
public record AlarmEventItemResponse(
    Integer id,
    AlarmCause cause,
    String method,
    boolean active,
    Instant triggeredAt,
    Instant dismissedAt,
    String dismissedBy) {

  /** Builds a response item from a persisted entity. */
  public static AlarmEventItemResponse fromEntity(AlarmEvent event) {
    return new AlarmEventItemResponse(
        event.getId(),
        event.getCause(),
        event.getMethod(),
        event.isActive(),
        event.getTriggeredAt(),
        event.getDismissedAt(),
        event.getDismissedBy());
  }
}
