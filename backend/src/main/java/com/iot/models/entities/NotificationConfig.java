package com.iot.models.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.UpdateTimestamp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity mapped to the {@code notification_config} table.
 *
 * <p>Stores a single row (singleton, id=1) indicating which {@link
 * com.iot.services.NotificationStrategy} is currently active. The admin can change it via {@code
 * PUT /api/admin/notification-strategy} from the frontend — no backend restart required.
 *
 * <p>Fields:
 *
 * <ul>
 *   <li>{@code strategy} — the active channel name: {@code CONSOLE}, {@code EMAIL}, or {@code SMS}
 *   <li>{@code updatedAt} — timestamp of the last strategy change (auto‑set on insert and update)
 * </ul>
 */
@Entity
@Table(name = "notification_config")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationConfig {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "strategy", nullable = false, length = 20)
  private String strategy;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
