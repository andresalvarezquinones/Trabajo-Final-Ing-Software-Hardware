/**
 * Alarm event types matching the backend `GET /api/alarms` response.
 *
 * @see docs/api-spec.md — `GET /api/alarms`
 */

/** Causes reported by the backend for alarm events. */
export type AlarmCause = "BRUTE_FORCE" | "DOOR_FORCED" | "IR_INTRUSION";

/** A single alarm event from `GET /api/alarms`. */
export interface AlarmEvent {
  id: number;
  cause: AlarmCause;
  method: string;
  active: boolean;
  triggeredAt: string;
  dismissedAt: string | null;
}

/** Unified response envelope used by the backend. */
export interface ApiResponse<T> {
  data: T;
  error: { code: string; message: string; status: number; details: unknown } | null;
  pagination: {
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
  } | null;
}

/** Props for the AlarmIndicator component. */
export interface AlarmIndicatorProps {
  latest?: AlarmEvent;
  loading?: boolean;
  error?: string | null;
}
