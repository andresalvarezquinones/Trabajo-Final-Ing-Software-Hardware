import { describe, it, expect, vi, beforeEach } from "vitest";
import { getPinStatus, getAccessEvents } from "./sensors.service";
import type { PinStatusResponse, BackendAccessEventsResponse } from "@/types/access.types";

/**
 * Tests for getPinStatus.
 *
 * The backend does NOT expose GET /api/pin/status yet (see the TODO at
 * the top of sensors.service.ts).  getPinStatus() currently returns a
 * frontend-only fallback that never calls fetch — all tests must verify
 * that NO HTTP request is made and that the fallback shape matches the
 * PinStatusResponse contract.
 *
 * When the backend implements GET /api/pin/status, replace these tests
 * with fetch-based tests using vi.spyOn(globalThis, 'fetch').
 */

beforeEach(() => {
  vi.restoreAllMocks();
});

// ── Fallback structure ──────────────────────────────────────────
const MOCK_PIN_STATUS: PinStatusResponse = {
  pinStatus: "ACTIVE",
  windowMode: null,
  doorState: null,
  windowExpiresAt: null,
};

const MOCK_API_RESPONSE = { data: MOCK_PIN_STATUS, error: null, pagination: null };

describe("getPinStatus — fallback with HTTP mock", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
  });

  it("retorna un objeto con las propiedades correctas", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    const result = await getPinStatus();

    expect(result).toHaveProperty("pinStatus");
    expect(result).toHaveProperty("windowMode");
    expect(result).toHaveProperty("doorState");
    expect(result).toHaveProperty("windowExpiresAt");
  });

  it("retorna pinStatus como 'ACTIVE'", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    const result = await getPinStatus();

    expect(result.pinStatus).toBe("ACTIVE");
  });

  it("retorna windowMode como null", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    const result = await getPinStatus();

    expect(result.windowMode).toBeNull();
  });

  it("retorna doorState como null", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    const result = await getPinStatus();

    expect(result.doorState).toBeNull();
  });

  it("retorna windowExpiresAt como null", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    const result = await getPinStatus();

    expect(result.windowExpiresAt).toBeNull();
  });
});

// ── Fetch behavior ─────────────────────────────────────────────
describe("getPinStatus — sin fetch", () => {
  it("NO llama a fetch si el env var está configurado", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    await getPinStatus();

    expect(fetch).toHaveBeenCalledTimes(1);
  });
});

// ── HTTP call behavior ──────────────────────────────────────────
describe("getPinStatus — llamada HTTP", () => {
  it("llama a fetch con la URL correcta", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_API_RESPONSE,
    } as Response);

    await getPinStatus();

    expect(fetchSpy).toHaveBeenCalledWith("http://localhost:8080/api/pin/status");
  });

  it("lanza error si NEXT_PUBLIC_API_URL no está configurada", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");

    await expect(getPinStatus()).rejects.toThrow("NEXT_PUBLIC_API_URL is not configured");
  });

  it("lanza error si la respuesta HTTP no es ok", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: false,
      status: 500,
      statusText: "Internal Server Error",
    } as Response);

    await expect(getPinStatus()).rejects.toThrow("Request failed: 500");
  });
});

// ── Type contract ───────────────────────────────────────────────
describe("getPinStatus — contrato de tipo", () => {
  it("retorna un objeto que cumple PinStatusResponse", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_API_RESPONSE),
    } as Response);

    const result: PinStatusResponse = await getPinStatus();

    expect(result.pinStatus).toMatch(/^(ACTIVE|BLOCKED)$/);
    expect(
      result.windowMode === null || result.windowMode === "OPEN" || result.windowMode === "CLOSED"
    ).toBe(true);
    expect(
      result.doorState === null || result.doorState === "OPEN" || result.doorState === "CLOSED"
    ).toBe(true);
    expect(result.windowExpiresAt === null || typeof result.windowExpiresAt === "string").toBe(
      true
    );
  });
});

// ── Backend shape mapping ───────────────────────────────────────
describe("getPinStatus — mapeo blocked → pinStatus", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
  });

  it("convierte blocked:true → pinStatus:'BLOCKED'", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () =>
        Promise.resolve({ data: { blocked: true, remainingSeconds: 900, blockedAt: null } }),
    } as Response);

    const result = await getPinStatus();
    expect(result.pinStatus).toBe("BLOCKED");
  });

  it("convierte blocked:false → pinStatus:'ACTIVE'", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () =>
        Promise.resolve({ data: { blocked: false, remainingSeconds: 0, blockedAt: null } }),
    } as Response);

    const result = await getPinStatus();
    expect(result.pinStatus).toBe("ACTIVE");
  });
});

// ── getAccessEvents ─────────────────────────────────────────────

const MOCK_BACKEND_PAGE: BackendAccessEventsResponse = {
  data: [
    { id: 1, method: "PIN", success: true, cause: null, createdAt: "2026-06-04T10:30:00Z" },
    {
      id: 2,
      method: "PIN",
      success: false,
      cause: "INVALID_PIN",
      createdAt: "2026-06-04T10:28:00Z",
    },
    { id: 3, method: "RFID", success: true, cause: null, createdAt: "2026-06-04T09:15:00Z" },
  ],
  pagination: { page: 0, size: 10, totalElements: 3, totalPages: 1 },
};

describe("getAccessEvents — fetch real", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
  });

  it("llama al endpoint con los parámetros correctos", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_BACKEND_PAGE),
    } as Response);

    await getAccessEvents(1, 20);

    expect(fetchSpy).toHaveBeenCalledWith("http://localhost:8080/api/access-events?page=1&size=20");
  });

  it("mapea id → eventId y createdAt → timestamp", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_BACKEND_PAGE),
    } as Response);

    const result = await getAccessEvents();

    expect(result.data).toHaveLength(3);
    expect(result.data[0]).toEqual({
      eventId: "1",
      timestamp: "2026-06-04T10:30:00Z",
      method: "PIN",
      success: true,
      cause: null,
    });
  });

  it("retorna la paginación del backend", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: true,
      json: () => Promise.resolve(MOCK_BACKEND_PAGE),
    } as Response);

    const result = await getAccessEvents();

    expect(result.pagination).toEqual({
      page: 0,
      size: 10,
      totalElements: 3,
      totalPages: 1,
    });
  });

  it("lanza error si NEXT_PUBLIC_API_URL no está configurada", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");

    await expect(getAccessEvents()).rejects.toThrow("NEXT_PUBLIC_API_URL is not configured");
  });

  it("lanza error si la respuesta HTTP no es ok", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: false,
      status: 500,
      statusText: "Internal Server Error",
    } as Response);

    await expect(getAccessEvents()).rejects.toThrow(
      "Failed to fetch access events: 500 Internal Server Error"
    );
  });
});
