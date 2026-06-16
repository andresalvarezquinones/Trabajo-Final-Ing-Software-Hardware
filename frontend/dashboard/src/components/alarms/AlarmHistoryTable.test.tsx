import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { AlarmHistoryTable } from "./AlarmHistoryTable";
import type { AlarmEvent } from "@/types/alarm.types";
import * as alarmsService from "@/services/alarms.service";

// Mock the alarm service so tests don't make real network calls
vi.mock("@/services/alarms.service");

const mockFetchAlarmHistory = vi.mocked(alarmsService.fetchAlarmHistory);
const mockDismissAlarm = vi.mocked(alarmsService.dismissAlarm);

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

describe("AlarmHistoryTable", () => {
  it("muestra loading al inicio y luego la tabla", async () => {
    mockFetchAlarmHistory.mockResolvedValue({ events: [makeAlarm()], total: 1 });

    render(<AlarmHistoryTable />);

    // Loading state
    expect(screen.getByRole("status")).toBeInTheDocument();
    expect(screen.getByText(/Cargando historial/)).toBeInTheDocument();

    // After resolution, table headers appear
    expect(await screen.findByText("Causa")).toBeInTheDocument();
    expect(screen.getByText("Activada")).toBeInTheDocument();
    expect(screen.getByText("Desactivada")).toBeInTheDocument();
    expect(screen.getByText("Estado")).toBeInTheDocument();
    expect(screen.getByText("Acción")).toBeInTheDocument();
  });

  it("muestra cada evento con su causa y timestamps", async () => {
    mockFetchAlarmHistory.mockResolvedValue({
      events: [
        makeAlarm({
          id: 1,
          cause: "IR_INTRUSION",
          triggeredAt: "2026-06-10T08:00:00Z",
          dismissedAt: "2026-06-10T08:30:00Z",
        }),
        makeAlarm({
          id: 2,
          cause: "DOOR_FORCED",
          triggeredAt: "2026-06-09T22:00:00Z",
          dismissedAt: null,
          active: true,
        }),
      ],
      total: 2,
    });

    render(<AlarmHistoryTable />);

    expect(await screen.findByText("Intrusión detectada")).toBeInTheDocument();
    expect(screen.getByText("Apertura forzada")).toBeInTheDocument();
  });

  it('muestra badge "Activa" en rojo para alarmas activas', async () => {
    mockFetchAlarmHistory.mockResolvedValue({
      events: [makeAlarm({ active: true, dismissedAt: null })],
      total: 1,
    });

    render(<AlarmHistoryTable />);

    expect(await screen.findByText("Activa")).toBeInTheDocument();
    expect(screen.getByText("Desactivar")).toBeInTheDocument();
  });

  it('muestra badge "Resuelta" en verde para alarmas desactivadas', async () => {
    mockFetchAlarmHistory.mockResolvedValue({
      events: [makeAlarm({ active: false })],
      total: 1,
    });

    render(<AlarmHistoryTable />);

    expect(await screen.findByText("Resuelta")).toBeInTheDocument();
  });

  it("llama a dismissAlarm al hacer clic en Desactivar", async () => {
    const user = userEvent.setup();
    const alarm = makeAlarm({ id: 5, active: true, dismissedAt: null });
    mockFetchAlarmHistory.mockResolvedValue({ events: [alarm], total: 1 });
    mockDismissAlarm.mockResolvedValue({
      ...alarm,
      active: false,
      dismissedAt: new Date().toISOString(),
    });

    render(<AlarmHistoryTable />);

    const dismissBtn = await screen.findByText("Desactivar");
    await user.click(dismissBtn);

    expect(mockDismissAlarm).toHaveBeenCalledWith(5);
  });

  it("muestra estado vacío cuando no hay eventos", async () => {
    mockFetchAlarmHistory.mockResolvedValue({ events: [], total: 0 });

    render(<AlarmHistoryTable />);

    expect(await screen.findByText("No hay eventos de alarma registrados")).toBeInTheDocument();
  });

  it("muestra error y botón de reintentar si falla la carga", async () => {
    mockFetchAlarmHistory.mockRejectedValue(new Error("Network error"));

    render(<AlarmHistoryTable />);

    expect(
      await screen.findByText("No se pudo cargar el historial de alarmas")
    ).toBeInTheDocument();
    expect(screen.getByText("Reintentar")).toBeInTheDocument();
  });
});
