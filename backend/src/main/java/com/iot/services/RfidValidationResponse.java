package com.iot.services;

/**
 * DTO returned by {@code POST /api/rfid/validate}.
 *
 * <p>Indicates whether the scanned RFID card is authorised for access and, if so, the alias of the
 * card owner.
 *
 * @param authorized {@code true} if the card exists and is active
 * @param cardDescription Human-readable name of the card owner, or {@code null} if not authorised
 */
public record RfidValidationResponse(boolean authorized, String cardDescription) {}
