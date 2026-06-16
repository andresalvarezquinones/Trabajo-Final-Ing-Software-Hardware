package com.iot.models.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity mapped to the {@code block_events} table.
 *
 * <p>Persists every PIN block event for traceability. The firmware enforces the block locally; the
 * backend only records what happened and reports status on demand.
 *
 * <p>Fields:
 *
 * <ul>
 *   <li>{@code id} — generated primary key
 *   <li>{@code startTime} — when the block started (server-side timestamp)
 *   <li>{@code durationMinutes} — how long this block lasts (default 15)
 *   <li>{@code active} — whether this block is still in effect
 *   <li>{@code cause} — what triggered the block: {@code BLOCKED}, {@code TIMEOUT}, {@code
 *       UNBLOCKED} (terminal)
 * </ul>
 */
@Entity
@Table(name = "block_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  /** Server-side timestamp — when this block started. */
  @Column(name = "start_time", nullable = false)
  private Instant startTime;

  /** Duration of the block in minutes (default 15 for brute-force blocks). */
  @Column(name = "duration_minutes", nullable = false)
  private int durationMinutes;

  /**
   * {@code true} while the block is still in effect, {@code false} after expiry or manual unblock.
   */
  @Column(name = "active", nullable = false)
  private boolean active;

  /**
   * Trigger cause: {@code BLOCKED} (brute force), {@code TIMEOUT} (30s window expired), {@code
   * UNBLOCKED} (admin manually closed).
   */
  @Column(name = "cause", nullable = false, length = 50)
  private String cause;
}
