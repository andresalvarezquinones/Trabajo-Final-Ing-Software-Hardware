package com.iot.web;

import java.util.Set;

import jakarta.validation.constraints.NotNull;

/**
 * Request body for {@code POST /api/access-events}.
 *
 * <p>The firmware reports the <em>result</em> of a local PIN or RFID check — the backend does NOT
 * re-validate locally, it only persists the event.
 *
 * @param method Access method ({@code PIN} or {@code RFID})
 * @param success {@code true} if the firmware granted access
 * @param cause Failure reason — required when {@code success = false}. PIN causes: {@code
 *     INVALID_PIN}, {@code BLOCKED}, {@code TIMEOUT}, {@code SYSTEM_ERROR}. RFID causes: {@code
 *     INVALID_CARD}, {@code MANUAL_LOCK}, {@code AUTO_LOCK}, {@code TIMEOUT}.
 */
public record AccessEventRequest(
    @NotNull(message = "method is required") String method,
    @NotNull(message = "success is required") Boolean success,
    String cause) {
  public static final Set<String> VALID_CAUSES =
      Set.of(
          // PIN causes
          "INVALID_PIN",
          "BLOCKED",
          "TIMEOUT",
          "SYSTEM_ERROR",
          // RFID causes
          "INVALID_CARD",
          "MANUAL_LOCK",
          "AUTO_LOCK",
          // Alarm causes (reported by firmware when door is forced while locked)
          "DOOR_FORCED");
}
