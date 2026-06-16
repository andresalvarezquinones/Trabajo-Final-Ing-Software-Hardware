package com.iot.services;

import java.time.Instant;

import com.iot.models.entities.AccessEvent;

/**
 * DTO for a single access event in the {@code GET /api/access-events} response list.
 *
 * @param id Unique event identifier
 * @param method Access method (PIN or RFID)
 * @param success Whether the attempt was authorised
 * @param cause Failure reason ({@code null} when {@code success = true})
 * @param createdAt Server-side timestamp
 */
public record AccessEventItemResponse(
    Integer id, String method, boolean success, String cause, Instant createdAt) {

  /** Builds a response item from a persisted entity. */
  public static AccessEventItemResponse fromEntity(AccessEvent event) {
    return new AccessEventItemResponse(
        event.getId(),
        event.getMethod().name(),
        event.isSuccess(),
        event.getCause(),
        event.getCreatedAt());
  }
}
