package com.iot.web;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for {@code POST /api/rfid/validate}.
 *
 * <p>The firmware sends the card UID; the backend checks whether the card is authorised and active.
 * The firmware may also include a {@code readerId} field, which Jackson silently ignores.
 *
 * @param uid Unique hardware identifier of the scanned RFID card
 */
public record RfidValidationRequest(@NotBlank(message = "uid is required") String uid) {}
