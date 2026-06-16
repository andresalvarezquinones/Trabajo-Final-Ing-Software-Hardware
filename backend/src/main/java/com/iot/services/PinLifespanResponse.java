package com.iot.services;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object representing the security health of the current PIN.
 *
 * <p>Analyses the PIN's age, historical lifespan patterns, and access activity to classify its
 * security status and provide recommendations in Spanish.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PinLifespanResponse {

  /** The current active PIN value. */
  private String currentPin;

  /** Number of days since the PIN was last changed. */
  private int daysSinceChange;

  /** Average lifespan in days of historical inactive PINs. */
  private double averageLifespanDays;

  /** Total number of PIN changes in history (total records - 1). */
  private int totalPinChanges;

  /** Number of successful access events since the last PIN change. */
  private int accessCountSinceChange;

  /** Security status in Spanish: "Seguro", "Advertencia", or "Crítico". */
  private String status;

  /** Human-readable recommendation in Spanish for the administrator. */
  private String recommendation;

  /** Suggested date for the next PIN change (updatedAt + 30 days). */
  private String nextChangeDate;
}
