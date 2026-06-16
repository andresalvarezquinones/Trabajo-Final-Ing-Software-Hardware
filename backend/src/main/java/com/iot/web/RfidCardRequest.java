package com.iot.web;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for {@code POST /api/rfid/cards}.
 *
 * <p>The admin provides the card UID and an description to identify the owner. The backend persists
 * the card with {@code active = true} so it is immediately authorised for access.
 *
 * @param uid Unique hardware identifier of the RFID card
 * @param description Human-readable name identifying the card owner
 */
public record RfidCardRequest(
    @NotBlank(message = "uid is required") String uid,
    @NotBlank(message = "description is required") String description) {}
