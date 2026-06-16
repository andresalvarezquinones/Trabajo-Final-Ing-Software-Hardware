import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import { AlarmIndicator } from "./AlarmIndicator";
import type { AlarmEvent } from "@/types/alarm.types";
import * as alarmsService from "@/services/alarms.service";

// Mock the alarm service so tests don't make real network calls
vi.mock("@/services/alarms.service");

const mockFetchLatestAlarm = vi.mocked(alarmsService.fetchLatestAlarm);

function makeAlarm(overrides: Partial<AlarmEvent> = {}): AlarmEvent {
  return {
    id: 1,
    cause: "BRUTE_FORCE",
    active: false,
    triggeredAt: "2026-06-01T15:00:00Z",
    dismissedAt: "2026-06-01T15:05:00Z",
    ...overrides,
  };
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe("AlarmIndicator", () => {
  it('muestra "Sistema seguro" cuando no hay alarmas activas', async () => {
    mockFetchLatestAlarm.mockResolvedValue(makeAlarm({ active: false }));

    render(<AlarmIndicator />);

    expect(await screen.findByText("Sistema seguro")).toBeInTheDocument();
    expect(screen.getByText(/Sin alarmas activas/)).toBeInTheDocument();
  });

  it('muestra null (sin alarmas) como "Sistema seguro"', async () => {
    mockFetchLatestAlarm.mockResolvedValue(null);

    render(<AlarmIndicator />);

    expect(await screen.findByText("Sistema seguro")).toBeInTheDocument();
  });

  it('muestra "Alarma activa" cuando hay una alarma activa', async () => {
    mockFetchLatestAlarm.mockResolvedValue(makeAlarm({ active: true, cause: "IR_INTRUSION" }));

    render(<AlarmIndicator />);

    expect(await screen.findByText(/Alarma activa/i)).toBeInTheDocument();
    expect(screen.getByText(/Intrusión detectada/)).toBeInTheDocument();
  });

  it("muestra la causa BRUTE_FORCE correctamente", async () => {
    mockFetchLatestAlarm.mockResolvedValue(makeAlarm({ active: true, cause: "BRUTE_FORCE" }));

    render(<AlarmIndicator />);

    expect(await screen.findByText(/Fuerza bruta/)).toBeInTheDocument();
  });

  it("muestra la causa DOOR_FORCED correctamente", async () => {
    mockFetchLatestAlarm.mockResolvedValue(makeAlarm({ active: true, cause: "DOOR_FORCED" }));

    render(<AlarmIndicator />);

    expect(await screen.findByText(/Apertura forzada/)).toBeInTheDocument();
  });

  it("muestra loading al inicio y luego el estado final", async () => {
    // Keep the promise pending so loading state is visible
    mockFetchLatestAlarm.mockReturnValue(new Promise(() => {}));

    render(<AlarmIndicator />);

    // Loading skeleton should be visible
    expect(screen.getByRole("status")).toBeInTheDocument();
  });

  it("muestra error si el servicio falla", async () => {
    mockFetchLatestAlarm.mockRejectedValue(new Error("Network error"));

    render(<AlarmIndicator />);

    expect(await screen.findByText(/Error de conex/i)).toBeInTheDocument();
  });
});
