package com.iot.services;

import java.time.Instant;

import com.iot.models.entities.RfidCard;

/**
 * DTO returned by the RFID card CRUD endpoints.
 *
 * <p>Represents the public view of an {@link RfidCard} — includes the card UID, owner description,
 * active status, creation timestamp, and last-updated timestamp.
 *
 * @param uid Unique hardware identifier of the RFID card
 * @param description Human-readable name identifying the card owner
 * @param active {@code true} if the card is authorised for access
 * @param createdAt Server-side timestamp set on insert
 * @param updatedAt Server-side timestamp updated on every write (soft delete, etc.)
 */
public record RfidCardResponse(
    String uid, String description, boolean active, Instant createdAt, Instant updatedAt) {

  /** Creates a response DTO from an {@link RfidCard} entity. */
  public static RfidCardResponse fromEntity(RfidCard card) {
    return new RfidCardResponse(
        card.getUid(),
        card.getDescription(),
        card.isActive(),
        card.getCreatedAt(),
        card.getUpdatedAt());
  }
}
