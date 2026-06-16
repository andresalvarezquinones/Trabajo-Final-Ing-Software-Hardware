package com.iot.services;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object representing the anomaly score for a specific access method.
 *
 * <p>Contains the Z-Score, classification in Spanish, and a human-readable recommendation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnomalyScoreResponse {

  /** The access method analysed: PIN or RFID. */
  private String method;

  /** The Z-Score calculated for the current interval. */
  private double score;

  /** Whether the score exceeds the anomaly threshold (|Z| > 2.5). */
  @JsonProperty("isAnomaly")
  private boolean isAnomaly;

  /** The threshold used for anomaly detection (default 2.5). */
  private double threshold;

  /** Classification in Spanish: "Normal", "Sospechoso", or "Anomalía". */
  private String classification;

  /** Number of failures in the current interval. */
  private int currentIntervalFailures;

  /** Historical mean (μ) of failures per interval over the last 7 days. */
  private double historicalMean;

  /** Historical standard deviation (σ) of failures per interval over the last 7 days. */
  private double historicalStdDev;

  /** Human-readable recommendation in Spanish for the administrator. */
  private String recommendation;
}
