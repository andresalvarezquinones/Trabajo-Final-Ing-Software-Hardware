import { describe, it, expect, beforeEach, afterEach, vi } from "vitest";
import { getRfidCards, addRfidCard, deleteRfidCard } from "./rfid.service";

const MOCK_CARD = {
  uid: "A1:B2:C3:D4:E5:F6",
  description: "Juan Pérez",
  active: true,
  createdAt: "2026-05-20T09:00:00Z",
};

function mockFetchOk(body: unknown) {
  return vi.spyOn(globalThis, "fetch").mockResolvedValue({
    ok: true,
    json: () => Promise.resolve(body),
  } as Response);
}

beforeEach(() => {
  vi.stubEnv("NEXT_PUBLIC_API_URL", "http://localhost:8080");
});

afterEach(() => {
  vi.restoreAllMocks();
});

describe("getRfidCards", () => {
  it("llama a GET /api/rfid/cards con page y size", async () => {
    const fetchSpy = mockFetchOk({
      data: [],
      error: null,
      pagination: { page: 0, size: 10, totalElements: 0, totalPages: 0 },
    });

    await getRfidCards(0, 10);

    expect(fetchSpy).toHaveBeenCalledWith("http://localhost:8080/api/rfid/cards?page=0&size=10");
  });

  it("retorna el envelope con data, error y pagination", async () => {
    mockFetchOk({
      data: [MOCK_CARD],
      error: null,
      pagination: { page: 0, size: 10, totalElements: 1, totalPages: 1 },
    });

    const result = await getRfidCards();

    expect(result).toHaveProperty("data");
    expect(result).toHaveProperty("error");
    expect(result).toHaveProperty("pagination");
  });

  it("data es un array de RfidCard", async () => {
    mockFetchOk({
      data: [MOCK_CARD],
      error: null,
      pagination: { page: 0, size: 10, totalElements: 1, totalPages: 1 },
    });

    const result = await getRfidCards();

    expect(Array.isArray(result.data)).toBe(true);
    expect(result.data[0]).toHaveProperty("uid");
    expect(result.data[0]).toHaveProperty("description");
    expect(result.data[0]).toHaveProperty("active");
    expect(result.data[0]).toHaveProperty("createdAt");
  });

  it("lanza error si la API no responde OK", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: false,
      status: 500,
    } as Response);

    await expect(getRfidCards()).rejects.toThrow("Failed to fetch RFID cards: 500");
  });

  it("lanza error si NEXT_PUBLIC_API_URL no está configurada", async () => {
    vi.stubEnv("NEXT_PUBLIC_API_URL", "");

    await expect(getRfidCards()).rejects.toThrow("NEXT_PUBLIC_API_URL is not configured");
  });
});

describe("addRfidCard", () => {
  it("hace POST a /api/rfid/cards con el body correcto", async () => {
    const fetchSpy = mockFetchOk({ data: MOCK_CARD, error: null, pagination: null });

    await addRfidCard({ uid: "A1:B2:C3:D4:E5:F6", description: "Juan Pérez", active: true });

    expect(fetchSpy).toHaveBeenCalledWith(
      "http://localhost:8080/api/rfid/cards",
      expect.objectContaining({
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ uid: "A1:B2:C3:D4:E5:F6", description: "Juan Pérez", active: true }),
      })
    );
  });

  it("retorna la tarjeta creada", async () => {
    mockFetchOk({ data: MOCK_CARD, error: null, pagination: null });

    const result = await addRfidCard({
      uid: "A1:B2:C3:D4:E5:F6",
      description: "Juan Pérez",
      active: true,
    });

    expect(result.data.uid).toBe("A1:B2:C3:D4:E5:F6");
    expect(result.data.description).toBe("Juan Pérez");
    expect(result.data.active).toBe(true);
    expect(result.error).toBeNull();
    expect(result.pagination).toBeNull();
  });

  it("lanza error si la API falla", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: false,
      status: 409,
    } as Response);

    await expect(
      addRfidCard({ uid: "A1:B2:C3:D4:E5:F6", description: "Juan Pérez", active: true })
    ).rejects.toThrow("Failed to create RFID card: 409");
  });
});

describe("deleteRfidCard", () => {
  it("hace DELETE a /api/rfid/cards/{uid}", async () => {
    const fetchSpy = mockFetchOk({ data: { message: "Eliminada" }, error: null, pagination: null });

    await deleteRfidCard("A1:B2:C3:D4:E5:F6");

    expect(fetchSpy).toHaveBeenCalledWith(
      "http://localhost:8080/api/rfid/cards/A1%3AB2%3AC3%3AD4%3AE5%3AF6",
      expect.objectContaining({ method: "DELETE" })
    );
  });

  it("retorna mensaje de confirmación", async () => {
    mockFetchOk({
      data: { message: "Tarjeta A1:B2:C3:D4:E5:F6 eliminada correctamente" },
      error: null,
      pagination: null,
    });

    const result = await deleteRfidCard("A1:B2:C3:D4:E5:F6");

    expect(result.data.message).toBe("Tarjeta A1:B2:C3:D4:E5:F6 eliminada correctamente");
    expect(result.error).toBeNull();
  });

  it("lanza error si la API falla", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue({
      ok: false,
      status: 404,
    } as Response);

    await expect(deleteRfidCard("NON:EXI:STENT:00:00")).rejects.toThrow(
      "Failed to delete RFID card: 404"
    );
  });
});
