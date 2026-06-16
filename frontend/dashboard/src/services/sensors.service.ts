import type {
  AccessEventCause,
  AccessEventDTO,
  AccessMethod,
  BackendAccessEventsResponse,
  PaginationInfo,
  PinStatusResponse,
} from "@/types/access.types";

/**
 * Returns the API base URL from the environment.
 * Read lazily inside functions so that unit tests can swap values using vi.stubEnv.
 */
function getApiBase(): string {
  return process.env.NEXT_PUBLIC_API_URL ?? "";
}

/**
 * Fallback PinStatusResponse used when the backend is not available.
 * The door sensor and time-window subsystems are not yet implemented
 * on the backend, so windowMode and doorState are reported as null.
 */
const FALLBACK_PIN_STATUS: PinStatusResponse = {
  pinStatus: "ACTIVE",
  windowMode: null,
  doorState: null,
  windowExpiresAt: null,
};

/** Raw shape returned by GET /api/pin/status (backend BlockStatusResponse). */
interface RawPinStatus {
  blocked: boolean;
  remainingSeconds?: number;
  blockedAt?: string | null;
}

/** Maps backend BlockStatusResponse to frontend PinStatusResponse. */
function mapPinStatus(raw: RawPinStatus): PinStatusResponse {
  return {
    pinStatus: raw.blocked ? "BLOCKED" : "ACTIVE",
    windowMode: null,
    doorState: null,
    windowExpiresAt: null,
  };
}

export async function getPinStatus(): Promise<PinStatusResponse> {
  const apiBase = getApiBase();
  if (!apiBase) throw new Error("NEXT_PUBLIC_API_URL is not configured");
  const res = await fetch(`${apiBase}/api/pin/status`);
  if (!res.ok) throw new Error(`Request failed: ${res.status}`);
  const body = await res.json();
  const raw = body.data as RawPinStatus;
  return raw ? mapPinStatus(raw) : FALLBACK_PIN_STATUS;
}

/**
 * Maps a raw backend access event item to the frontend-facing DTO.
 *
 * Backend → Frontend mapping:
 *   id (number)    → eventId (string)
 *   createdAt (ISO) → timestamp (string)
 *   method         → method    (pass-through, cast to union)
 *   success        → success   (pass-through)
 *   cause          → cause     (pass-through, cast to union)
 */
function mapAccessEvent(item: BackendAccessEventsResponse["data"][number]): AccessEventDTO {
  return {
    eventId: String(item.id),
    timestamp: item.createdAt,
    method: item.method as AccessMethod,
    success: item.success,
    cause: item.cause as AccessEventCause | null,
  };
}

/**
 * Fetches historical security access logs with pagination.
 *
 * Calls the real GET /api/access-events endpoint, maps backend fields
 * (id, createdAt) to frontend fields (eventId, timestamp), and returns
 * the mapped data together with pagination metadata.
 *
 * Does NOT use the generic `request<T>` helper because this function
 * needs both the `data` array AND the `pagination` envelope.
 *
 * @param page - Page number (0-based). Default 0.
 * @param size - Items per page. Default 10.
 * @returns The mapped access events array and pagination info.
 */
export async function getAccessEvents(
  page = 0,
  size = 10
): Promise<{ data: AccessEventDTO[]; pagination: PaginationInfo }> {
  const apiBase = getApiBase();

  if (!apiBase) {
    throw new Error("NEXT_PUBLIC_API_URL is not configured");
  }

  const url = `${apiBase}/api/access-events?page=${page}&size=${size}`;
  const res = await fetch(url);

  if (!res.ok) {
    throw new Error(`Failed to fetch access events: ${res.status} ${res.statusText}`);
  }

  const body: BackendAccessEventsResponse = await res.json();
  const data = body.data.map(mapAccessEvent);

  return { data, pagination: body.pagination };
}

export type { AccessEventDTO, PinStatusResponse };

/**
 * Sends an admin unblock request to the backend.
 * Called when the admin clicks "Desbloquear" on the blocked-PIN banner.
 *
 * POST /api/pin/unblock — the backend marks the active block as resolved
 * and the firmware detects the change via polling GET /api/pin/status.
 */
export async function unblockPin(): Promise<void> {
  const apiBase = getApiBase();
  if (!apiBase) throw new Error("NEXT_PUBLIC_API_URL is not configured");
  const res = await fetch(`${apiBase}/api/pin/unblock`, { method: "POST" });
  if (!res.ok) throw new Error(`Unblock failed: ${res.status}`);
}
