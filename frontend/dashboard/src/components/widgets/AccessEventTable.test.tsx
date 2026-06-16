import { describe, it, expect, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { AccessEventTable, type AccessEventTableProps } from "./AccessEventTable";
import type { AccessEventDTO, PaginationInfo } from "@/types/access.types";

// ── Factory helpers ─────────────────────────────────────────────

const EVENTS: AccessEventDTO[] = [
  {
    eventId: "1",
    timestamp: "2026-06-04T10:30:00Z",
    method: "PIN",
    success: true,
    cause: null,
  },
  {
    eventId: "2",
    timestamp: "2026-06-04T10:28:00Z",
    method: "PIN",
    success: false,
    cause: "INVALID_PIN",
  },
];

const PAGINATION: PaginationInfo = {
  page: 0,
  size: 10,
  totalElements: 2,
  totalPages: 1,
};

function makeProps(overrides: Partial<AccessEventTableProps> = {}): AccessEventTableProps {
  return {
    events: overrides.events ?? EVENTS,
    pagination: overrides.pagination ?? PAGINATION,
    loading: overrides.loading ?? false,
    error: overrides.error ?? null,
    page: overrides.page ?? 0,
    onPrevious: overrides.onPrevious ?? vi.fn(),
    onNext: overrides.onNext ?? vi.fn(),
  };
}

// ── Loading state ──────────────────────────────────────────────
describe("AccessEventTable — loading", () => {
  it("muestra spinner mientras carga", () => {
    render(<AccessEventTable {...makeProps({ loading: true })} />);

    expect(screen.getByText("Cargando eventos...")).toBeInTheDocument();
  });
});

// ── Error state ────────────────────────────────────────────────
describe("AccessEventTable — error", () => {
  it("muestra mensaje de error cuando el fetch falla", () => {
    render(<AccessEventTable {...makeProps({ error: "Network error" })} />);

    expect(screen.getByText("Error al cargar eventos")).toBeInTheDocument();
    expect(screen.getByText("Network error")).toBeInTheDocument();
  });
});

// ── Empty state ────────────────────────────────────────────────
describe("AccessEventTable — vacío", () => {
  it("muestra mensaje cuando no hay eventos", () => {
    render(
      <AccessEventTable
        {...makeProps({
          events: [],
          pagination: { page: 0, size: 10, totalElements: 0, totalPages: 0 },
        })}
      />
    );

    expect(screen.getByText("No hay eventos de acceso registrados")).toBeInTheDocument();
  });
});

// ── Data rendering ─────────────────────────────────────────────
describe("AccessEventTable — datos", () => {
  it("renderiza los eventos exitosos correctamente", () => {
    render(<AccessEventTable {...makeProps()} />);

    expect(screen.getByText("Historial de Accesos")).toBeInTheDocument();
    expect(screen.getByText("Éxito")).toBeInTheDocument();
    expect(screen.getAllByText("PIN").length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText("—")).toBeInTheDocument();
  });

  it("renderiza eventos fallidos con su causa", () => {
    render(<AccessEventTable {...makeProps()} />);

    expect(screen.getByText("Fallo")).toBeInTheDocument();
    expect(screen.getByText("PIN inválido")).toBeInTheDocument();
  });

  it("tiene las columnas correctas", () => {
    render(<AccessEventTable {...makeProps()} />);

    expect(screen.getByText("Fecha / Hora")).toBeInTheDocument();
    expect(screen.getByText("Tipo")).toBeInTheDocument();
    expect(screen.getByText("Método")).toBeInTheDocument();
    expect(screen.getByText("Causa")).toBeInTheDocument();
  });
});

// ── Pagination ─────────────────────────────────────────────────
describe("AccessEventTable — paginación", () => {
  it("botón Anterior deshabilitado en página 0", () => {
    render(<AccessEventTable {...makeProps({ page: 0 })} />);

    expect(screen.getByText("← Anterior")).toBeDisabled();
  });

  it("llama onNext al hacer clic en Siguiente", async () => {
    const onNext = vi.fn();

    render(
      <AccessEventTable
        {...makeProps({
          page: 0,
          pagination: { page: 0, size: 2, totalElements: 3, totalPages: 2 },
          onNext,
        })}
      />
    );

    await userEvent.click(screen.getByText("Siguiente →"));
    expect(onNext).toHaveBeenCalledTimes(1);
  });

  it("llama onPrevious al hacer clic en Anterior desde página > 0", async () => {
    const onPrevious = vi.fn();

    render(
      <AccessEventTable
        {...makeProps({
          page: 1,
          pagination: { page: 1, size: 2, totalElements: 3, totalPages: 2 },
          onPrevious,
        })}
      />
    );

    await userEvent.click(screen.getByText("← Anterior"));
    expect(onPrevious).toHaveBeenCalledTimes(1);
  });

  it("botón Siguiente deshabilitado en la última página", () => {
    render(
      <AccessEventTable
        {...makeProps({
          page: 1,
          pagination: { page: 1, size: 10, totalElements: 20, totalPages: 2 },
        })}
      />
    );

    expect(screen.getByText("Siguiente →")).toBeDisabled();
  });

  it("muestra información de la página actual", () => {
    render(
      <AccessEventTable
        {...makeProps({
          pagination: { page: 0, size: 10, totalElements: 20, totalPages: 2 },
        })}
      />
    );

    expect(screen.getByText(/Página 1 de 2/)).toBeInTheDocument();
    expect(screen.getByText(/20 eventos/)).toBeInTheDocument();
  });
});
