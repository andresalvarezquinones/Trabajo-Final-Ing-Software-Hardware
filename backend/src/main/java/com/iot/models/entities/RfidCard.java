package com.iot.models.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity mapped to the {@code rfid_cards} table.
 *
 * <p>Stores authorised RFID cards with their unique hardware UID, a human-readable description, and
 * active status. The UID is the natural primary key — it comes from the physical card and is used
 * by the firmware to validate access.
 *
 * <p>Fields:
 *
 * <ul>
 *   <li>{@code uid} — physical card UID, natural PK
 *   <li>{@code description} — human-readable name identifying the card owner
 *   <li>{@code active} — whether the card is currently authorised
 *   <li>{@code createdAt} — server-side timestamp, set on insert
 * </ul>
 */
@Entity
@Table(name = "rfid_cards")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RfidCard {

  @Id
  @Column(name = "uid", nullable = false, length = 50)
  private String uid;

  @Column(name = "description", nullable = false, length = 100)
  private String description;

  @Column(name = "active", nullable = false)
  private boolean active;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
