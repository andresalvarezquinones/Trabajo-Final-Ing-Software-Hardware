import type {
  AccessFrequencyData,
  AnalyticsDataEnvelope,
  AnomalyScoreResponse,
  IntervalData,
  PinLifespanResponse,
} from "@/types/analytics.types";
import type { ApiResponseEnvelope } from "@/types/access.types";

/**
 * Returns the API base URL from the environment.
 * Read lazily inside functions so that unit tests can swap values using vi.stubEnv.
 * Shared pattern used across all frontend service modules.
 */
function getApiBase(): string {
  return process.env.NEXT_PUBLIC_API_URL ?? "";
}

// ── Pin Security (ST-010) ──────────────────────────────────────

/**
 * Fetches the PIN security health analysis.
 *
 * Consumes GET /api/analytics/pin-security.
 * Returns the current PIN's age, historical averages, classification status
 * ("Seguro" / "Advertencia" / "Crítico") and a recommendation in Spanish.
 *
 * @returns The PIN lifespan security analysis.
 * @throws Error if the API base URL is not configured, the request fails,
 *               or the response envelope is empty.
 */
export async function getPinSecurity(): Promise<PinLifespanResponse> {
  const apiBase = getApiBase();

  if (!apiBase) {
    throw new Error("NEXT_PUBLIC_API_URL is not configured");
  }

  const url = `${apiBase}/api/analytics/pin-security`;
  const res = await fetch(url);

  if (!res.ok) {
    throw new Error(`Failed to fetch PIN security: ${res.status} ${res.statusText || "Error"}`);
  }

  const body: AnalyticsDataEnvelope<PinLifespanResponse> = await res.json();

  if (!body.data) {
    throw new Error("Unexpected empty response from PIN security endpoint");
  }

  return body.data;
}

// ── Failure Anomaly (ST-009) ───────────────────────────────────

/**
 * Fetches the failure anomaly Z-Score analysis for the given access method.
 *
 * Consumes GET /api/analytics/failure-anomaly.
 * Defaults to method=PIN, windowMinutes=15 matching the backend defaults.
 *
 * @param method - Access method to analyse ("PIN" | "RFID", default "PIN").
 * @param windowMinutes - Analysis window in minutes (default 15).
 * @returns The anomaly score with classification and recommendation.
 * @throws Error if the API base URL is not configured, the request fails,
 *               or the response envelope is empty.
 */
export async function getFailureAnomaly(
  method: string = "PIN",
  windowMinutes: number = 15,
): Promise<AnomalyScoreResponse> {
  const apiBase = getApiBase();

  if (!apiBase) {
    throw new Error("NEXT_PUBLIC_API_URL is not configured");
  }

  const params = new URLSearchParams({
    method,
    windowMinutes: String(windowMinutes),
  });
  const url = `${apiBase}/api/analytics/failure-anomaly?${params.toString()}`;
  const res = await fetch(url);

  if (!res.ok) {
    throw new Error(
      `Failed to fetch failure anomaly: ${res.status} ${res.statusText || "Error"}`,
    );
  }

  const body: AnalyticsDataEnvelope<AnomalyScoreResponse> = await res.json();

  if (!body.data) {
    throw new Error("Unexpected empty response from failure anomaly endpoint");
  }

  return body.data;
}

// ── Access Frequency (ST-008) ──────────────────────────────────

/**
 * Fetches access frequency data with optional window and interval size.
 *
 * NOTE: `window` is required because the backend controller has no default value
 * for this parameter. Omitting it causes a 400 Bad Request.
 *
 * @param window - Look-back window: "1H" (default), "6H", or "24H".
 * @param intervalMinutes - Bucket size in minutes (default 15, must be > 0).
 * @returns The AccessFrequencyData containing the ordered list of interval buckets.
 *
 * @throws Error if NEXT_PUBLIC_API_URL is not configured.
 * @throws Error if the HTTP response is not ok.
 * @throws Error if the response body has no data.
 */
export async function getAccessFrequency(
  window: string = "1H",
  intervalMinutes: number = 15,
): Promise<AccessFrequencyData> {
  const apiBase = getApiBase();

  if (!apiBase) {
    throw new Error("NEXT_PUBLIC_API_URL is not configured");
  }

  const params = new URLSearchParams({
    window,
    intervalMinutes: String(intervalMinutes),
  });

  const res = await fetch(`${apiBase}/api/analytics/access-frequency?${params}`);

  if (!res.ok) {
    // Attempt to extract error message from standard API envelope.
    // If the response body is not JSON, fall back to a generic message.
    let message: string;
    try {
      const body: ApiResponseEnvelope<AccessFrequencyData> = await res.json();
      message = body.error?.message ?? `HTTP ${res.status}`;
    } catch {
      message = `Failed to fetch access frequency: ${res.status} ${res.statusText || "Error"}`;
    }
    throw new Error(message);
  }

  const body: ApiResponseEnvelope<AccessFrequencyData> = await res.json();

  if (body.data === null || body.data === undefined) {
    throw new Error("Unexpected empty response");
  }

  return body.data;
}

export type { AccessFrequencyData, IntervalData };
