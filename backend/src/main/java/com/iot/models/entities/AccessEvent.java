package com.iot.models.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;

import com.iot.models.enums.AccessMethod;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity mapped to the {@code access_events} table.
 *
 * <p>Stores every access attempt reported by the firmware (PIN or RFID). The timestamp ({@code
 * createdAt}) is generated server-side — the backend does NOT trust the firmware's clock. Each row
 * is immutable after creation.
 *
 * <p>Used by ST-004 (POST /api/access-events) and the audit log feature (ST-008).
 *
 * <p>Fields:
 *
 * <ul>
 *   <li>{@code id} — generated primary key
 *   <li>{@code method} — access method used (PIN / RFID)
 *   <li>{@code success} — whether the attempt was authorised
 *   <li>{@code cause} — failure reason (nullable, required when success = false)
 *   <li>{@code createdAt} — server-side timestamp, set on insert
 * </ul>
 */
@Entity
@Table(name = "access_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  /** Access method used by the firmware (PIN or RFID). */
  @Enumerated(EnumType.STRING)
  @Column(name = "method", nullable = false, length = 20)
  private AccessMethod method;

  /** {@code true} if the firmware granted access, {@code false} otherwise. */
  @Column(name = "success", nullable = false)
  private boolean success;

  /**
   * Failure reason. Required when {@code success = false}. Allowed values: {@code INVALID_PIN},
   * {@code BLOCKED}, {@code TIMEOUT}, {@code SYSTEM_ERROR}.
   */
  @Column(name = "cause", length = 100)
  private String cause;

  /** Server-side timestamp — set once on insert, never updated. */
  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
