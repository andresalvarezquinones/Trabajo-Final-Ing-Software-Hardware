import { describe, it, expect } from "vitest";
import { getAccessEvents } from "./access-events.service";

/**
 * @deprecated This test file covers the old mock implementation.
 *
 * Since FASE 2 (ST-008), the real data fetching lives in
 * sensors.service.ts → getAccessEvents(). The AccessEventTable
 * no longer imports from access-events.service.ts.
 *
 * These tests are preserved as a reference but are no longer
 * representative of the production data flow.
 *
 * TODO: Delete this file together with access-events.service.ts
 *       once FASE 2 is verified.
 */

// ── Envelope structure ─────────────────────────────────────────
describe("getAccessEvents — envelope structure", () => {
  it("retorna un objeto con data, error y pagination", async () => {
    const result = await getAccessEvents();

    expect(result).toHaveProperty("data");
    expect(result).toHaveProperty("error");
    expect(result).toHaveProperty("pagination");
    expect(result.error).toBeNull();
  });

  it("data es un array de AccessEvent", async () => {
    const result = await getAccessEvents();

    expect(Array.isArray(result.data)).toBe(true);
    if (result.data.length > 0) {
      const event = result.data[0];
      expect(event).toHaveProperty("eventId");
      expect(event).toHaveProperty("timestamp");
      expect(event).toHaveProperty("method");
      expect(event).toHaveProperty("success");
      // cause puede ser string o null
      expect(event).toHaveProperty("cause");
    }
  });

  it("pagination contiene page, size, totalElements, totalPages", async () => {
    const result = await getAccessEvents();

    expect(result.pagination).toHaveProperty("page", 0);
    expect(result.pagination).toHaveProperty("size", 10);
    expect(result.pagination).toHaveProperty("totalElements");
    expect(result.pagination).toHaveProperty("totalPages");
  });
});

// ── Pagination ─────────────────────────────────────────────────
describe("getAccessEvents — paginación", () => {
  it("retorna la página solicitada correctamente", async () => {
    // Total mock events = 25, size = 10 => 3 pages
    const page0 = await getAccessEvents(0, 10);
    expect(page0.pagination.page).toBe(0);
    expect(page0.data.length).toBe(10);

    const page1 = await getAccessEvents(1, 10);
    expect(page1.pagination.page).toBe(1);
    expect(page1.data.length).toBe(10);

    const page2 = await getAccessEvents(2, 10);
    expect(page2.pagination.page).toBe(2);
    expect(page2.data.length).toBe(5); // remaining items
  });

  it("retorna página vacía si se excede el total", async () => {
    const result = await getAccessEvents(99, 10);
    expect(result.data.length).toBe(0);
  });

  it("totalElements y totalPages reflejan el total correcto", async () => {
    const result = await getAccessEvents(0, 10);
    expect(result.pagination.totalElements).toBe(25);
    expect(result.pagination.totalPages).toBe(3);
  });

  it("respeta el size parametrizado", async () => {
    const result = await getAccessEvents(0, 5);
    expect(result.data.length).toBe(5);
    expect(result.pagination.size).toBe(5);
    expect(result.pagination.totalPages).toBe(5); // 25 / 5 = 5
  });
});

// ── Type filter ────────────────────────────────────────────────
describe("getAccessEvents — filtro por tipo", () => {
  it("sin filtro devuelve todos los eventos", async () => {
    const result = await getAccessEvents(0, 50);
    expect(result.data.length).toBeGreaterThan(0);
  });

  it("con type=SUCCESS devuelve solo eventos exitosos", async () => {
    const result = await getAccessEvents(0, 50, "SUCCESS");
    expect(result.data.every((e) => e.success)).toBe(true);
  });

  it("con type=FAILURE devuelve solo eventos fallidos", async () => {
    const result = await getAccessEvents(0, 50, "FAILURE");
    expect(result.data.every((e) => !e.success)).toBe(true);
  });
});

// ── Data integrity ─────────────────────────────────────────────
describe("getAccessEvents — integridad de datos", () => {
  it("cada evento exitoso tiene cause null", async () => {
    const result = await getAccessEvents(0, 50);
    const successes = result.data.filter((e) => e.success);
    successes.forEach((e) => {
      expect(e.cause).toBeNull();
    });
  });

  it("cada evento fallido tiene una causa no vacía", async () => {
    const result = await getAccessEvents(0, 50);
    const failures = result.data.filter((e) => !e.success);
    failures.forEach((e) => {
      expect(e.cause).toBeTruthy();
    });
  });

  it("los métodos son siempre PIN o RFID", async () => {
    const result = await getAccessEvents(0, 50);
    result.data.forEach((e) => {
      expect(["PIN", "RFID"]).toContain(e.method);
    });
  });

  it("los eventId son strings no vacíos", async () => {
    const result = await getAccessEvents(0, 50);
    result.data.forEach((e) => {
      expect(typeof e.eventId).toBe("string");
      expect(e.eventId.length).toBeGreaterThan(0);
    });
  });
});
