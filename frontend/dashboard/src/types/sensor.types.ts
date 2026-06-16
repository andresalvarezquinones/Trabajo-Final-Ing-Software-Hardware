/**
 * This file holds all TypeScript interfaces matching the backend API response shapes.
 *
 * - {@link SensorReading} — shape returned by GET /sensors (id, sensorId, temperature, humidity, createdAt)
 * - {@link Alert} — alert payload for the dashboard (sensorId, message, severity, triggeredAt)
 * - {@link PinStatusData} — shape returned by GET /api/pin/status (pinStatus, windowMode, doorState, windowExpiresAt)
 */

/** Severity level for dashboard alerts, ordered from least to most critical. */
export type AlertSeverity = "low" | "medium" | "high";

/**
 * A single sensor reading record from the backend.
 *
 * @property id - Auto-increment database identifier.
 * @property sensorId - Logical sensor identifier (e.g. "sensor-01").
 * @property temperature - Temperature in degrees Celsius.
 * @property humidity - Relative humidity percentage (0–100).
 * @property createdAt - ISO-8601 timestamp of when the reading was recorded.
 */
export interface SensorReading {
  id: number;
  sensorId: string;
  temperature: number;
  humidity: number;
  createdAt: string;
}

/**
 * A dashboard alert triggered by a sensor condition.
 *
 * @property sensorId - The sensor that triggered the alert.
 * @property message - Human-readable alert description.
 * @property severity - Alert severity level.
 * @property triggeredAt - ISO-8601 timestamp of when the alert fired.
 */
export interface Alert {
  sensorId: string;
  message: string;
  severity: AlertSeverity;
  triggeredAt: string;
}

/** ────────────── PIN / DOOR STATUS (DN-041 / ST-005) ────────────── */

/** @see GET /api/pin/status — `pinStatus` field */
export type PinStatus = "ACTIVE" | "BLOCKED";

/** @see GET /api/pin/status — `windowMode` field */
export type WindowMode = "OPEN" | "CLOSED";

/** @see GET /api/pin/status — `doorState` field */
export type DoorState = "OPEN" | "CLOSED";

/**
 * The `data` payload consumed by the door status indicator widget.
 *
 * `windowMode` and `doorState` are nullable because the backend
 * {@code GET /api/pin/status} only returns a {@code BlockStatusResponse}
 * ({@code blocked / remainingSeconds / blockedAt}). The door sensor and
 * time-window subsystems are not yet implemented on the backend, so the
 * mapper sets these to {@code null}.
 *
 * @see PinStatusResponse in access.types.ts (equivalent shape)
 */
export interface PinStatusData {
  pinStatus: PinStatus;
  windowMode: WindowMode | null;
  doorState: DoorState | null;
  windowExpiresAt: string | null;
}

/** Props for chart/widget components — keeps components free of inline type definitions. */
export interface TemperatureChartProps {
  data: SensorReading[];
}

export interface HumidityChartProps {
  data: SensorReading[];
}

export interface SensorComparisonChartProps {
  data: SensorReading[];
}

export interface LatestReadingCardProps {
  reading: SensorReading;
}

export interface AlertBadgeProps {
  alert: Alert;
}

/**
 * Props for {@link DoorStatusIndicator}.
 * Expects the full PinStatusData payload to determine the composite state.
 */
export interface DoorStatusIndicatorProps {
  status: PinStatusData;
}

/** ────────────── ACCESS EVENTS (DN-041 / ST-006) ────────────── */

/**
 * A single access event record from GET /api/access-events.
 *
 * @see docs/api-spec.md for the full contract.
 * @property eventId - UUID identifying the event.
 * @property timestamp - ISO-8601 timestamp of when the event occurred.
 * @property method - Access method used: "PIN" or "RFID".
 * @property success - Whether the access was authorized.
 * @property cause - Present only when success is false.
 *   Values: INVALID_PIN | BLOCKED | BRUTE_FORCE_DETECTED | SYSTEM_ERROR.
 */
export interface AccessEvent {
  eventId: string;
  timestamp: string;
  method: "PIN" | "RFID";
  success: boolean;
  cause: string | null;
}

/**
 * Pagination metadata included in the GET /api/access-events response.
 *
 * @see docs/api-spec.md for the full contract.
 */
export interface AccessEventPagination {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/**
 * Full envelope returned by GET /api/access-events.
 * Matches the unified response format defined in docs/api-spec.md.
 */
export interface AccessEventApiResponse {
  data: AccessEvent[];
  error: null;
  pagination: AccessEventPagination;
}
