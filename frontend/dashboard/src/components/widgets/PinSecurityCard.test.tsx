import { describe, it, expect, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { PinSecurityCard, type PinSecurityCardProps } from "./PinSecurityCard";
import type { PinLifespanResponse } from "@/types/analytics.types";

// ── Mocks ──────────────────────────────────────────────────────

const mockPush = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: mockPush }),
}));

// ── Factory ────────────────────────────────────────────────────

function makePinLifespanData(overrides: Partial<PinLifespanResponse> = {}): PinLifespanResponse {
  return {
    currentPin: "****",
    daysSinceChange: 10,
    averageLifespanDays: 18,
    totalPinChanges: 5,
    accessCountSinceChange: 42,
    status: "Seguro",
    recommendation: "PIN saludable",
    nextChangeDate: "2026-06-25T00:00:00Z",
    ...overrides,
  };
}

function makeProps(overrides: Partial<PinSecurityCardProps> = {}): PinSecurityCardProps {
  return {
    data: makePinLifespanData(),
    loading: false,
    error: null,
    ...overrides,
  };
}

// ── Loading state ──────────────────────────────────────────────

describe("PinSecurityCard — loading", () => {
  it("muestra spinner mientras carga", () => {
    render(<PinSecurityCard {...makeProps({ loading: true })} />);

    expect(screen.getByText("Cargando seguridad del PIN...")).toBeInTheDocument();
  });
});

// ── Error state ────────────────────────────────────────────────

describe("PinSecurityCard — error", () => {
  it("muestra mensaje de error cuando el fetch falla", () => {
    render(<PinSecurityCard {...makeProps({ error: "Network error" })} />);

    expect(screen.getByText("Error al cargar seguridad del PIN")).toBeInTheDocument();
    expect(screen.getByText("Network error")).toBeInTheDocument();
  });
});

// ── Empty state ────────────────────────────────────────────────

describe("PinSecurityCard — empty", () => {
  it("muestra placeholder cuando data es null", () => {
    render(<PinSecurityCard {...makeProps({ data: null })} />);

    expect(screen.getByText("Seguridad del PIN — no disponible")).toBeInTheDocument();
  });
});

// ── Success state — "Seguro" ───────────────────────────────────

describe("PinSecurityCard — estado Seguro", () => {
  it("muestra el número de días desde el último cambio como métrica principal", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({ daysSinceChange: 10 }),
        })}
      />
    );

    expect(screen.getByText("10")).toBeInTheDocument();
    expect(screen.getByText("días desde el último cambio")).toBeInTheDocument();
  });

  it("muestra el badge 'Seguro' con estilo verde", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({ status: "Seguro" }),
        })}
      />
    );

    const badge = screen.getByText("Seguro");
    expect(badge).toBeInTheDocument();
  });

  it("muestra la recomendación", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({ recommendation: "PIN saludable" }),
        })}
      />
    );

    expect(screen.getByText("PIN saludable")).toBeInTheDocument();
  });

  it("muestra las métricas secundarias", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({
            averageLifespanDays: 18,
            totalPinChanges: 5,
            accessCountSinceChange: 42,
          }),
        })}
      />
    );

    expect(screen.getByText("18 días")).toBeInTheDocument();
    expect(screen.getByText("5")).toBeInTheDocument();
    expect(screen.getByText("42")).toBeInTheDocument();
  });

  it("muestra la próxima fecha de cambio recomendada", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({ nextChangeDate: "2026-06-25T00:00:00Z" }),
        })}
      />
    );

    expect(screen.getByText(/25\/06\/2026/)).toBeInTheDocument();
  });
});

// ── Success state — "Advertencia" ──────────────────────────────

describe("PinSecurityCard — estado Advertencia", () => {
  it("muestra el badge 'Advertencia' con estilo amarillo", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({
            status: "Advertencia",
            daysSinceChange: 20,
            recommendation: "Cambiar PIN recomendado",
          }),
        })}
      />
    );

    expect(screen.getByText("Advertencia")).toBeInTheDocument();
    expect(screen.getByText("20")).toBeInTheDocument();
    expect(screen.getByText("Cambiar PIN recomendado")).toBeInTheDocument();
  });
});

// ── Success state — "Crítico" ──────────────────────────────────

describe("PinSecurityCard — estado Crítico", () => {
  it("muestra el badge 'Crítico' con estilo rojo", () => {
    render(
      <PinSecurityCard
        {...makeProps({
          data: makePinLifespanData({
            status: "Crítico",
            daysSinceChange: 35,
            recommendation: "Cambio de PIN obligatorio",
          }),
        })}
      />
    );

    expect(screen.getByText("Crítico")).toBeInTheDocument();
    expect(screen.getByText("35")).toBeInTheDocument();
    expect(screen.getByText("Cambio de PIN obligatorio")).toBeInTheDocument();
  });
});

// ── Navigation ─────────────────────────────────────────────────

describe("PinSecurityCard — navegación", () => {
  it("el botón 'Cambiar PIN' navega a /pin al hacer click", async () => {
    const user = userEvent.setup();

    render(<PinSecurityCard {...makeProps()} />);

    const button = screen.getByText("Cambiar PIN");
    await user.click(button);

    expect(mockPush).toHaveBeenCalledWith("/pin");
  });
});
