/**
 * @deprecated This module is OBSOLETE since FASE 2 (ST-008).
 *
 * The real GET /api/access-events endpoint is now called via
 * sensors.service.ts → getAccessEvents(), which maps the backend
 * fields (id, createdAt) to frontend fields (eventId, timestamp)
 * and returns pagination metadata.
 *
 * The AccessEventTable component no longer imports this file — it
 * receives data via props from dashboard-content.tsx.
 *
 * The mock data and the AccessEventApiResponse type were specific
 * to the old mock-based approach. The real backend uses a different
 * shape (BackendAccessEventItem, BackendAccessEventsResponse).
 *
 * ================================================================
 * TODO: Delete this file and its test file once FASE 2 is verified.
 * ================================================================
 *
 * Legacy doc kept for reference:
 * ================================================================
 * TODO (ST-006 → ST-007): Replace mock data with real fetch
 * ================================================================
 *
 * CURRENT STATE (historical): Returns mock data to decouple frontend
 * development from the backend endpoint.
 *
 * WHEN THE BACKEND IS READY (DONE in FASE 2):
 *   1. Delete the MOCK_EVENTS constant and the delay() helper.
 *   2. Remove the entire mock filtering/slicing logic below.
 *   3. Verify the response envelope still matches AccessEventApiResponse.
 *
 * REAL ENDPOINT CONTRACT (from docs/api-spec.md):
 *   GET /api/access-events?page=0&size=10&type=SUCCESS|FAILURE
 *
 *   Response envelope:
 *   { data: AccessEvent[], error: null, pagination: { page, size, totalElements, totalPages } }
 *
 * NOTE: The api-spec.md is outdated. The actual backend uses:
 *   - `success` (boolean) instead of `type` (string) query param
 *   - `id` (Integer) and `createdAt` (Instant) instead of `eventId` and `timestamp`
 */

import type { AccessEvent, AccessEventApiResponse } from "@/types/sensor.types";

/** ── Mock helpers (delete when backend is ready) ── */

function delay(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

/**
 * 25 deterministic mock events spanning 5 days.
 *
 * Covers all combinations:
 *   - success / failure
 *   - PIN / RFID
 *   - All cause types (INVALID_PIN, BLOCKED, BRUTE_FORCE_DETECTED, SYSTEM_ERROR)
 *
 * TODO: Delete this constant once GET /api/access-events exists.
 */
const MOCK_EVENTS: AccessEvent[] = [
  // ── 2026-06-04 ──
  {
    eventId: "e1a2b3c4-0001-4000-8000-000000000001",
    timestamp: "2026-06-04T10:30:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0002-4000-8000-000000000002",
    timestamp: "2026-06-04T10:28:00Z",
    method: "PIN",
    success: false,
    cause: "INVALID_PIN",
  },
  {
    eventId: "e1a2b3c4-0003-4000-8000-000000000003",
    timestamp: "2026-06-04T09:15:00Z",
    method: "RFID",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0004-4000-8000-000000000004",
    timestamp: "2026-06-04T08:45:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0005-4000-8000-000000000005",
    timestamp: "2026-06-04T08:00:00Z",
    method: "PIN",
    success: false,
    cause: "BLOCKED",
  },
  // ── 2026-06-03 ──
  {
    eventId: "e1a2b3c4-0006-4000-8000-000000000006",
    timestamp: "2026-06-03T18:20:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0007-4000-8000-000000000007",
    timestamp: "2026-06-03T17:55:00Z",
    method: "PIN",
    success: false,
    cause: "INVALID_PIN",
  },
  {
    eventId: "e1a2b3c4-0008-4000-8000-000000000008",
    timestamp: "2026-06-03T17:55:00Z",
    method: "PIN",
    success: false,
    cause: "INVALID_PIN",
  },
  {
    eventId: "e1a2b3c4-0009-4000-8000-000000000009",
    timestamp: "2026-06-03T16:30:00Z",
    method: "RFID",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0010-4000-8000-000000000010",
    timestamp: "2026-06-03T14:00:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0011-4000-8000-000000000011",
    timestamp: "2026-06-03T12:10:00Z",
    method: "PIN",
    success: false,
    cause: "BRUTE_FORCE_DETECTED",
  },
  // ── 2026-06-02 ──
  {
    eventId: "e1a2b3c4-0012-4000-8000-000000000012",
    timestamp: "2026-06-02T22:00:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0013-4000-8000-000000000013",
    timestamp: "2026-06-02T20:15:00Z",
    method: "PIN",
    success: false,
    cause: "SYSTEM_ERROR",
  },
  {
    eventId: "e1a2b3c4-0014-4000-8000-000000000014",
    timestamp: "2026-06-02T18:30:00Z",
    method: "RFID",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0015-4000-8000-000000000015",
    timestamp: "2026-06-02T15:45:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0016-4000-8000-000000000016",
    timestamp: "2026-06-02T12:00:00Z",
    method: "PIN",
    success: false,
    cause: "INVALID_PIN",
  },
  // ── 2026-06-01 ──
  {
    eventId: "e1a2b3c4-0017-4000-8000-000000000017",
    timestamp: "2026-06-01T23:30:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0018-4000-8000-000000000018",
    timestamp: "2026-06-01T21:10:00Z",
    method: "RFID",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0019-4000-8000-000000000019",
    timestamp: "2026-06-01T19:00:00Z",
    method: "PIN",
    success: false,
    cause: "BLOCKED",
  },
  {
    eventId: "e1a2b3c4-0020-4000-8000-000000000020",
    timestamp: "2026-06-01T16:20:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0021-4000-8000-000000000021",
    timestamp: "2026-06-01T14:00:00Z",
    method: "PIN",
    success: false,
    cause: "INVALID_PIN",
  },
  {
    eventId: "e1a2b3c4-0022-4000-8000-000000000022",
    timestamp: "2026-06-01T10:30:00Z",
    method: "RFID",
    success: true,
    cause: null,
  },
  // ── 2026-05-31 ──
  {
    eventId: "e1a2b3c4-0023-4000-8000-000000000023",
    timestamp: "2026-05-31T15:00:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "e1a2b3c4-0024-4000-8000-000000000024",
    timestamp: "2026-05-31T12:30:00Z",
    method: "PIN",
    success: false,
    cause: "BRUTE_FORCE_DETECTED",
  },
  {
    eventId: "e1a2b3c4-0025-4000-8000-000000000025",
    timestamp: "2026-05-31T09:00:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
];

/** ── Public API ── */

/**
 * Fetches access events with optional pagination and type filter.
 *
 * @param page - Page number (0-based). Default 0.
 * @param size - Items per page. Default 10.
 * @param type - Optional filter: 'SUCCESS' or 'FAILURE'.
 * @returns The AccessEventApiResponse envelope.
 *
 * TODO: Replace entire body with a real fetch call. The real implementation
 *       should follow the same pattern as sensors.service.ts:
 *
 *       ```
 *       const apiBase = process.env.NEXT_PUBLIC_API_URL ?? '';
 *       if (!apiBase) throw new Error('NEXT_PUBLIC_API_URL is not configured');
 *
 *       const params = new URLSearchParams({
 *         page: String(page),
 *         size: String(size),
 *       });
 *       if (type) params.set('type', type);
 *
 *       const response = await fetch(`${apiBase}/api/access-events?${params}`);
 *       if (!response.ok) {
 *         throw new Error(
 *           `Failed to fetch access events: ${response.status} ${response.statusText}`,
 *         );
 *       }
 *
 *       return response.json() as Promise<AccessEventApiResponse>;
 *       ```
 */
export async function getAccessEvents(
  page: number = 0,
  size: number = 10,
  type?: "SUCCESS" | "FAILURE"
): Promise<AccessEventApiResponse> {
  // ── Simulate network latency ──
  // TODO: Remove this delay() call when replacing with real fetch.
  await delay(400);

  // ── Filter mock data ──
  // TODO: Remove the entire filtering/slicing block once the backend is ready.
  let filtered = [...MOCK_EVENTS];

  if (type === "SUCCESS") {
    filtered = filtered.filter((e) => e.success);
  } else if (type === "FAILURE") {
    filtered = filtered.filter((e) => !e.success);
  }

  // Guarantee descending chronological order as specified in the API contract
  // (docs/api-spec.md: "ordenados cronológicamente de forma descendente").
  // The real backend sorts by timestamp DESC; the mock must do the same.
  filtered.sort((a, b) => new Date(b.timestamp).getTime() - new Date(a.timestamp).getTime());

  const totalElements = filtered.length;
  const totalPages = Math.ceil(totalElements / size);
  const start = page * size;
  const paged = filtered.slice(start, start + size);

  return {
    data: paged,
    error: null,
    pagination: {
      page,
      size,
      totalElements,
      totalPages,
    },
  };
}
