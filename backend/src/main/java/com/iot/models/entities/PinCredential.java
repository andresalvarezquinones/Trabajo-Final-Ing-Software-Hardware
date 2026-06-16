package com.iot.models.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity mapped to the {@code pin_credentials} table.
 *
 * <p>Stores the plaintext PIN for the ESP32 firmware. Only one record should be {@code active} at a
 * time.
 *
 * <p>Fields:
 *
 * <ul>
 *   <li>{@code id} — generated primary key
 *   <li>{@code pin} — 4-digit plaintext PIN
 *   <li>{@code active} — whether this PIN is the currently valid one
 *   <li>{@code createdAt} — set on insert, never changes
 *   <li>{@code updatedAt} — updated automatically on every change
 * </ul>
 */
@Entity
@Table(name = "pin_credentials")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PinCredential {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  /** Plaintext 4-digit PIN. */
  @Column(name = "pin", nullable = false, length = 4)
  private String pin;

  /**
   * Whether this PIN credential is currently active. The firmware polls for the active PIN via
   * {@code GET /api/pin/current}.
   */
  @Column(name = "active", nullable = false)
  private boolean active;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
