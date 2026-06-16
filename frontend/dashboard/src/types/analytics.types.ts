/**
 * TypeScript types for the HU-008 analytics API endpoints.
 *
 * These types match the actual backend responses from:
 * - GET /api/analytics/pin-security
 * - GET /api/analytics/access-frequency
 * - GET /api/analytics/failure-anomaly
 *
 * Only the types needed for the currently active subtask are included.
 * Add new types as subtasks are implemented.
 */

// ── PIN Security (ST-010) ──────────────────────────────────────

/** Security status of the current PIN, as returned by the backend in Spanish. */
export type PinSecurityStatus = "Seguro" | "Advertencia" | "Crítico";

/**
 * Response from GET /api/analytics/pin-security.
 *
 * Analyses the PIN's age, historical lifespan patterns, and access activity.
 * All user-facing text is in Spanish for direct frontend consumption.
 */
export interface PinLifespanResponse {
  /** The current active PIN value (masked as "****"). */
  currentPin: string;

  /** Number of days since the PIN was last changed. */
  daysSinceChange: number;

  /** Average lifespan in days of historical inactive PINs. */
  averageLifespanDays: number;

  /** Total number of PIN changes in history. */
  totalPinChanges: number;

  /** Number of successful access events since the last PIN change. */
  accessCountSinceChange: number;

  /**
   * Security status in Spanish: "Seguro", "Advertencia", or "Crítico".
   *
   * @see PinSecurityStatus
   */
  status: PinSecurityStatus;

  /** Human-readable recommendation in Spanish for the administrator. */
  recommendation: string;

  /** Suggested date for the next PIN change (ISO-8601 UTC). */
  nextChangeDate: string;
}

// ── Failure Anomaly (ST-009) ───────────────────────────────────

/**
 * Z-Score classification values from the backend, returned in Spanish.
 *
 * - "Normal"      → |Z| ≤ 2.0
 * - "Sospechoso"  → 2.0 < |Z| ≤ 2.5
 * - "Anomalía"    → |Z| > 2.5
 */
export type AnomalyClassification = "Normal" | "Sospechoso" | "Anomalía";

/**
 * Response from GET /api/analytics/failure-anomaly.
 *
 * Contains the Z-Score analysis of failed access attempts for a given method,
 * the classification in Spanish, and a human-readable recommendation.
 */
export interface AnomalyScoreResponse {
  /** The access method analysed: PIN or RFID. */
  method: string;

  /** The Z-Score calculated for the current interval. */
  score: number;

  /** Whether the score exceeds the anomaly threshold (|Z| > 2.5). */
  isAnomaly: boolean;

  /** The threshold used for anomaly detection (default 2.5). */
  threshold: number;

  /** Classification in Spanish: "Normal", "Sospechoso", or "Anomalía". */
  classification: AnomalyClassification;

  /** Number of failures in the current interval. */
  currentIntervalFailures: number;

  /** Historical mean (μ) of failures per interval over the last 7 days. */
  historicalMean: number;

  /** Historical standard deviation (σ) of failures per interval over the last 7 days. */
  historicalStdDev: number;

  /** Human-readable recommendation in Spanish for the administrator. */
  recommendation: string;
}

// ── Access Frequency (ST-008) ──────────────────────────────────

/**
 * A single time bucket in the access frequency analysis.
 *
 * Each bucket aggregates all access events that fall within a fixed interval
 * (e.g. 15 minutes) and summarises them with counts and derived metrics.
 */
export interface IntervalData {
  /** The start of the interval in ISO-8601 UTC format (e.g. "2026-06-15T14:00:00Z"). */
  intervalStart: string;

  /** Total number of access events (both successful and failed) in this interval. */
  totalCount: number;

  /** Number of successful access attempts in this interval. */
  successCount: number;

  /** Number of failed access attempts (totalCount - successCount). */
  failureCount: number;

  /** Number of events that used the PIN method. */
  pinCount: number;

  /** Number of events that used the RFID method. */
  rfidCount: number;

  /**
   * Rolling average of totalCount across this interval and the two previous ones.
   * Smooths short-term fluctuations while tracking recent trend.
   */
  rollingAverage: number;

  /**
   * Ratio of successful attempts to total attempts (successCount / totalCount).
   * Returns 0.0 when the bucket is empty to avoid division by zero.
   */
  successRate: number;
}

/**
 * Top-level response for the access frequency endpoint.
 *
 * Contains a chronological list of time buckets produced by the rolling average algorithm.
 */
export interface AccessFrequencyData {
  /** The sequence of time intervals, ordered from oldest to newest. */
  intervals: IntervalData[];
}

/**
 * Supported look-back windows for the access frequency endpoint.
 * The backend parses these into absolute cutoff instants:
 * - "1H": events from the last hour
 * - "6H": events from the last 6 hours
 * - "24H": events from the last 24 hours
 */
export type AccessFrequencyWindow = "1H" | "6H" | "24H";

// ── API envelope ───────────────────────────────────────────────

/**
 * Wrapper for the analytics endpoints response envelope.
 *
 * Unlike the general API envelope, analytics endpoints only wrap the
 * payload under a `data` key — no `error` or `pagination` fields.
 *
 * @example
 * ```json
 * { "data": { "currentPin": "****", ... } }
 * ```
 */
export interface AnalyticsDataEnvelope<T> {
  data: T;
}
