package com.iot.services;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object representing a single time bucket in the access frequency analysis.
 *
 * <p>Each bucket aggregates all access events that fall within a fixed interval (e.g. 15 minutes)
 * and summarises them with counts and derived metrics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntervalData {

  /** The start of the interval in ISO-8601 UTC format (e.g. "2026-06-15T14:00:00Z"). */
  private String intervalStart;

  /** Total number of access events (both successful and failed) in this interval. */
  private int totalCount;

  /** Number of successful access attempts in this interval. */
  private int successCount;

  /** Number of failed access attempts (totalCount - successCount). */
  private int failureCount;

  /** Number of events that used the PIN method. */
  private int pinCount;

  /** Number of events that used the RFID method. */
  private int rfidCount;

  /**
   * Rolling average of totalCount across this interval and the two previous ones. Smooths
   * short-term fluctuations while tracking recent trend.
   */
  private double rollingAverage;

  /**
   * Ratio of successful attempts to total attempts (successCount / totalCount). Returns 0.0 when
   * the bucket is empty to avoid division by zero.
   */
  private double successRate;
}
