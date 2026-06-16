export type PinStatusValue = "ACTIVE" | "BLOCKED";
export type WindowMode = "OPEN" | "CLOSED";
export type DoorState = "OPEN" | "CLOSED";
export type AccessMethod = "PIN" | "RFID";
export type AccessEventCause = "INVALID_PIN" | "BLOCKED" | "BRUTE_FORCE_DETECTED" | "SYSTEM_ERROR";
export type AccessEventType = "SUCCESS" | "FAILURE";

/**
 * Frontend-facing PIN / door status.
 *
 * `windowMode` and `doorState` are nullable because the backend
 * {@code GET /api/pin/status} returns a {@code BlockStatusResponse} that
 * only contains {@code blocked / remainingSeconds / blockedAt}.
 * The door sensor and time-window subsystems are not yet implemented
 * on the backend, so these fields are reported as {@code null}
 * until the backend expands its contract.
 */
export interface PinStatusResponse {
  pinStatus: PinStatusValue;
  windowMode: WindowMode | null;
  doorState: DoorState | null;
  windowExpiresAt: string | null;
}

export interface AccessEventDTO {
  eventId: string;
  timestamp: string;
  method: AccessMethod;
  success: boolean;
  cause: AccessEventCause | null;
}

export interface PaginationInfo {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiError {
  code: string;
  message: string;
  details: Array<{ field: string; message: string }> | null;
}

export interface ApiResponseEnvelope<T> {
  data: T | null;
  error: ApiError | null;
  pagination: PaginationInfo | null;
}

/**
 * Raw item shape from the backend GET /api/access-events response.
 * The backend returns `id` (Integer) and `createdAt` (Instant) —
 * NOT `eventId` and `timestamp` as documented in the API spec.
 */
export interface BackendAccessEventItem {
  id: number;
  method: string;
  success: boolean;
  cause: string | null;
  createdAt: string;
}

/**
 * 200 OK response from GET /api/access-events as the backend actually returns it.
 * Note: the backend omits the `error` field on success — only `data` and `pagination` are present.
 */
export interface BackendAccessEventsResponse {
  data: BackendAccessEventItem[];
  pagination: PaginationInfo;
}
