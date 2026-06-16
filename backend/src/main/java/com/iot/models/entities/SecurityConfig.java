package com.iot.models.entities;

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
 * JPA entity mapped to the {@code security_config} table.
 *
 * <p>Stores a single row of configurable security parameters. The firmware reads these at boot via
 * {@code GET /api/security/config} and enforces them locally. The admin can modify them via {@code
 * PUT /api/security/config} from the frontend.
 *
 * <p>Fields:
 *
 * <ul>
 *   <li>{@code id} — fixed value 1 (singleton row)
 *   <li>{@code maxAttempts} — failed attempts before brute-force block (default 5)
 *   <li>{@code windowSeconds} — sliding window for counting failures (default 45)
 *   <li>{@code blockMinutes} — how long the block lasts (default 15)
 *   <li>{@code postPinWindowSeconds} — window after correct PIN to open the door (default 30)
 * </ul>
 */
@Entity
@Table(name = "security_config")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityConfig {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "max_attempts", nullable = false)
  private int maxAttempts;

  @Column(name = "window_seconds", nullable = false)
  private int windowSeconds;

  @Column(name = "block_minutes", nullable = false)
  private int blockMinutes;

  @Column(name = "post_pin_window_seconds", nullable = false)
  private int postPinWindowSeconds;
}
