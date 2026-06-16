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

import com.iot.models.enums.AlarmCause;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity mapped to the {@code alarm_events} table.
 *
 * <p>Stores every security alarm event (brute force, door forced, IR intrusion) with its current
 * active state and timestamps. Used by HU-007 ST-001 (GET /api/alarms) for the security dashboard.
 */
@Entity
@Table(name = "alarm_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlarmEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  /** The type of alarm that was triggered. */
  @Enumerated(EnumType.STRING)
  @Column(name = "cause", nullable = false, length = 20)
  private AlarmCause cause;

  @Column(name = "method", nullable = false, length = 10)
  private String method;

  /** Whether this alarm is still active ({@code true}) or has been dismissed ({@code false}). */
  @Column(name = "active", nullable = false)
  private boolean active;

  /** Server-side timestamp of when the alarm was triggered — set once, never updated. */
  @CreationTimestamp
  @Column(name = "triggered_at", nullable = false, updatable = false)
  private Instant triggeredAt;

  /** Timestamp of when the alarm was dismissed. {@code null} while the alarm is active. */
  @Column(name = "dismissed_at")
  private Instant dismissedAt;

  /**
   * Who dismissed the alarm. {@code null} while active, set to {@code "unknown"} if not provided.
   */
  @Column(name = "dismissed_by", length = 100)
  private String dismissedBy;
}
