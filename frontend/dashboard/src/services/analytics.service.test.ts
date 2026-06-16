import { describe, it, expect, vi, beforeEach } from "vitest";
import { getAccessFrequency, getFailureAnomaly, getPinSecurity } from "./analytics.service";
import type { ApiResponseEnvelope } from "@/types/access.types";
import type {
  AccessFrequencyData,
  AnomalyScoreResponse,
  IntervalData,
  PinLifespanResponse,
} from "@/types/analytics.types";

const API_URL = "http://localhost:8080";

// ── Shared mock data ───────────────────────────────────────────

const MOCK_PIN_OK_RESPONSE: { data: PinLifespanResponse } = {
  data: {
    currentPin: "****",
    daysSinceChange: 10,
    averageLifespanDays: 18,
    totalPinChanges: 5,
    accessCountSinceChange: 42,
    status: "Seguro",
    recommendation: "PIN saludable",
    nextChangeDate: "2026-06-25T00:00:00Z",
  },
};

const MOCK_ANOMALY_OK_RESPONSE: { data: AnomalyScoreResponse } = {
  data: {
    method: "PIN",
    score: 0.24,
    isAnomaly: false,
    threshold: 2.5,
    classification: "Normal",
    currentIntervalFailures: 2,
    historicalMean: 1.8,
    historicalStdDev: 0.84,
    recommendation: "Patrón de accesos PIN normal",
  },
};

const MOCK_INTERVALS: IntervalData[] = [
  {
    intervalStart: "2026-06-15T14:00:00Z",
    totalCount: 5,
    successCount: 4,
    failureCount: 1,
    pinCount: 3,
    rfidCount: 2,
    rollingAverage: 5.0,
    successRate: 0.8,
  },
  {
    intervalStart: "2026-06-15T14:15:00Z",
    totalCount: 3,
    successCount: 3,
    failureCount: 0,
    pinCount: 2,
    rfidCount: 1,
    rollingAverage: 4.0,
    successRate: 1.0,
  },
];

const MOCK_FREQUENCY_OK_RESPONSE: ApiResponseEnvelope<AccessFrequencyData> = {
  data: { intervals: MOCK_INTERVALS },
  error: null,
  pagination: null,
};

beforeEach(() => {
  vi.restoreAllMocks();
});

// ════════════════════════════════════════════════════════════════
//  getPinSecurity (ST-010)
// ════════════════════════════════════════════════════════════════

describe("getPinSecurity — configuracion", () => {
  it("lanza error si NEXT_PUBLIC_API_URL no está definida", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");

    await expect(getPinSecurity()).rejects.toThrow("NEXT_PUBLIC_API_URL is not configured");
  });
});

describe("getPinSecurity — fetch exitoso", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("retorna PinLifespanResponse cuando el fetch es exitoso", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_PIN_OK_RESPONSE,
    } as Response);

    const result = await getPinSecurity();

    expect(result).toEqual(MOCK_PIN_OK_RESPONSE.data);
  });

  it("hace fetch a la URL correcta", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_PIN_OK_RESPONSE,
    } as Response);

    await getPinSecurity();

    expect(fetchSpy).toHaveBeenCalledWith(`${API_URL}/api/analytics/pin-security`);
  });
});

describe("getPinSecurity — errores HTTP", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("lanza error cuando la respuesta HTTP no es ok", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: false,
      status: 500,
      statusText: "Internal Server Error",
    } as Response);

    await expect(getPinSecurity()).rejects.toThrow(
      "Failed to fetch PIN security: 500 Internal Server Error",
    );
  });

  it("lanza error cuando el body no tiene data", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => ({ data: null }),
    } as Response);

    await expect(getPinSecurity()).rejects.toThrow(
      "Unexpected empty response from PIN security endpoint",
    );
  });
});

// ════════════════════════════════════════════════════════════════
//  getFailureAnomaly (ST-009)
// ════════════════════════════════════════════════════════════════

describe("getFailureAnomaly — configuracion", () => {
  it("lanza error si NEXT_PUBLIC_API_URL no está definida", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");

    await expect(getFailureAnomaly()).rejects.toThrow("NEXT_PUBLIC_API_URL is not configured");
  });
});

describe("getFailureAnomaly — fetch exitoso", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("retorna AnomalyScoreResponse cuando el fetch es exitoso", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_ANOMALY_OK_RESPONSE,
    } as Response);

    const result = await getFailureAnomaly();

    expect(result).toEqual(MOCK_ANOMALY_OK_RESPONSE.data);
  });

  it("hace fetch a la URL correcta con parametros por defecto", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_ANOMALY_OK_RESPONSE,
    } as Response);

    await getFailureAnomaly();

    expect(fetchSpy).toHaveBeenCalledWith(
      `${API_URL}/api/analytics/failure-anomaly?method=PIN&windowMinutes=15`,
    );
  });

  it("usa parametros custom cuando se pasan", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        data: { ...MOCK_ANOMALY_OK_RESPONSE.data, method: "RFID" },
      }),
    } as Response);

    await getFailureAnomaly("RFID", 10);

    expect(fetchSpy).toHaveBeenCalledWith(
      `${API_URL}/api/analytics/failure-anomaly?method=RFID&windowMinutes=10`,
    );
  });
});

describe("getFailureAnomaly — errores HTTP", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("lanza error cuando la respuesta HTTP no es ok", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: false,
      status: 400,
      statusText: "Bad Request",
    } as Response);

    await expect(getFailureAnomaly()).rejects.toThrow(
      "Failed to fetch failure anomaly: 400 Bad Request",
    );
  });

  it("lanza error cuando el body no tiene data", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => ({ data: null }),
    } as Response);

    await expect(getFailureAnomaly()).rejects.toThrow(
      "Unexpected empty response from failure anomaly endpoint",
    );
  });
});

// ════════════════════════════════════════════════════════════════
//  getAccessFrequency (ST-008)
// ════════════════════════════════════════════════════════════════

describe("getAccessFrequency — configuration", () => {
  it("throws when NEXT_PUBLIC_API_URL is not set", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");

    await expect(getAccessFrequency()).rejects.toThrow(
      "NEXT_PUBLIC_API_URL is not configured",
    );
  });
});

describe("getAccessFrequency — successful fetch", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("returns AccessFrequencyData when the fetch is successful", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_FREQUENCY_OK_RESPONSE,
    } as Response);

    const result = await getAccessFrequency();

    expect(result).toEqual(MOCK_FREQUENCY_OK_RESPONSE.data);
    expect(result.intervals).toHaveLength(2);
    expect(result.intervals[0].totalCount).toBe(5);
  });

  it("uses default window and intervalMinutes when called without arguments", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_FREQUENCY_OK_RESPONSE,
    } as Response);

    await getAccessFrequency();

    expect(fetchSpy).toHaveBeenCalledWith(
      `${API_URL}/api/analytics/access-frequency?window=1H&intervalMinutes=15`,
    );
  });

  it("uses custom window and intervalMinutes when provided", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => MOCK_FREQUENCY_OK_RESPONSE,
    } as Response);

    await getAccessFrequency("24H", 30);

    expect(fetchSpy).toHaveBeenCalledWith(
      `${API_URL}/api/analytics/access-frequency?window=24H&intervalMinutes=30`,
    );
  });

  it("unwraps the unified response envelope (body.data)", async () => {
    const nested: ApiResponseEnvelope<AccessFrequencyData> = {
      data: {
        intervals: [
          {
            intervalStart: "2026-06-15T10:00:00Z",
            totalCount: 10,
            successCount: 8,
            failureCount: 2,
            pinCount: 6,
            rfidCount: 4,
            rollingAverage: 7.5,
            successRate: 0.8,
          },
        ],
      },
      error: null,
      pagination: null,
    };

    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => nested,
    } as Response);

    const result = await getAccessFrequency("6H", 15);

    expect(result).toEqual(nested.data);
    expect(result.intervals).toHaveLength(1);
    expect(result.intervals[0].totalCount).toBe(10);
    expect(result.intervals[0].rollingAverage).toBe(7.5);
  });
});

describe("getAccessFrequency — HTTP errors", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("throws on non-ok response (500)", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: false,
      status: 500,
      statusText: "Internal Server Error",
    } as Response);

    await expect(getAccessFrequency()).rejects.toThrow(
      "Failed to fetch access frequency: 500 Internal Server Error",
    );
  });

  it("throws on non-ok response (400) with backend error message", async () => {
    const errorBody: ApiResponseEnvelope<AccessFrequencyData> = {
      data: null,
      error: {
        code: "VALIDATION_ERROR",
        message: "Invalid window: INVALID. Supported: 1H, 6H, 24H",
        details: null,
      },
      pagination: null,
    };

    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: false,
      status: 400,
      statusText: "Bad Request",
      json: async () => errorBody,
    } as Response);

    await expect(getAccessFrequency()).rejects.toThrow(
      "Invalid window: INVALID. Supported: 1H, 6H, 24H",
    );
  });

  it("propagates network errors", async () => {
    vi.spyOn(globalThis, "fetch").mockRejectedValueOnce(new Error("Network error"));

    await expect(getAccessFrequency()).rejects.toThrow("Network error");
  });
});

describe("getAccessFrequency — empty response", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", API_URL);
  });

  it("throws when body.data is null", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => ({ data: null, error: null, pagination: null }),
    } as Response);

    await expect(getAccessFrequency()).rejects.toThrow("Unexpected empty response");
  });

  it("returns empty intervals array when backend has no data", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        data: { intervals: [] },
        error: null,
        pagination: null,
      }),
    } as Response);

    const result = await getAccessFrequency();
    expect(result.intervals).toEqual([]);
  });
});
