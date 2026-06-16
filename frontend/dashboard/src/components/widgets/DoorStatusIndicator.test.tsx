import { describe, it, expect } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import { DoorStatusIndicator } from "./DoorStatusIndicator";
import { PinStatusSubject } from "@/lib/observer";

function notifyStatus(overrides: Record<string, unknown> = {}) {
  PinStatusSubject.getInstance().notifyPinStatus({
    pinStatus: "ACTIVE",
    windowMode: "CLOSED",
    doorState: "CLOSED",
    windowExpiresAt: null,
    ...overrides,
  } as Parameters<typeof PinStatusSubject.prototype.notifyPinStatus>[0]);
}

describe("DoorStatusIndicator — prioridad 1: PIN bloqueado", () => {
  it("muestra 'PIN bloqueado' cuando pinStatus es BLOCKED", async () => {
    render(<DoorStatusIndicator />);
    notifyStatus({ pinStatus: "BLOCKED" });

    await waitFor(() => {
      expect(screen.getByText("PIN bloqueado")).toBeInTheDocument();
    });
    expect(screen.getByText("El PIN de seguridad está bloqueado")).toBeInTheDocument();
  });

  it("usa el icono de candado (Lock) y bordes rojos", async () => {
    const { container } = render(<DoorStatusIndicator />);
    notifyStatus({ pinStatus: "BLOCKED" });

    await waitFor(() => {
      const card = container.firstChild as HTMLElement;
      expect(card.className).toContain("red");
    });

    const svg = container.querySelector("svg");
    expect(svg).toBeInTheDocument();
  });

  it("sigue mostrando BLOCKED aunque la puerta esté OPEN (domina)", async () => {
    render(<DoorStatusIndicator />);
    notifyStatus({ pinStatus: "BLOCKED", doorState: "OPEN" });

    await waitFor(() => {
      expect(screen.getByText("PIN bloqueado")).toBeInTheDocument();
    });
    expect(screen.queryByText("Portón abierto")).not.toBeInTheDocument();
  });
});

describe("DoorStatusIndicator — prioridad 2: puerta abierta", () => {
  it("muestra 'Portón abierto' cuando doorState es OPEN", async () => {
    render(<DoorStatusIndicator />);
    notifyStatus({ doorState: "OPEN" });

    await waitFor(() => {
      expect(screen.getByText("Portón abierto")).toBeInTheDocument();
    });
    expect(screen.getByText("El portón está abierto")).toBeInTheDocument();
  });

  it("usa el icono de puerta abierta (DoorOpen) y bordes verdes", async () => {
    const { container } = render(<DoorStatusIndicator />);
    notifyStatus({ doorState: "OPEN" });

    await waitFor(() => {
      const card = container.firstChild as HTMLElement;
      expect(card.className).toContain("green");
    });
  });
});

describe("DoorStatusIndicator — prioridad 3: cerrado con PIN activo", () => {
  it("muestra 'Portón cerrado' cuando doorState=CLOSED y pinStatus=ACTIVE", async () => {
    render(<DoorStatusIndicator />);
    notifyStatus({ doorState: "CLOSED", pinStatus: "ACTIVE" });

    await waitFor(() => {
      expect(screen.getByText("Portón cerrado")).toBeInTheDocument();
    });
    expect(screen.getByText("El portón está cerrado con PIN activo")).toBeInTheDocument();
  });

  it("usa el icono de puerta cerrada (DoorClosed) y bordes grises", async () => {
    const { container } = render(<DoorStatusIndicator />);
    notifyStatus({ doorState: "CLOSED", pinStatus: "ACTIVE" });

    await waitFor(() => {
      const card = container.firstChild as HTMLElement;
      expect(card.className).toContain("gray");
    });
  });
});

describe("DoorStatusIndicator — datos no disponibles del backend", () => {
  it("muestra estado no disponible cuando doorState es null", async () => {
    render(<DoorStatusIndicator />);
    notifyStatus({ doorState: null, windowMode: null });

    await waitFor(() => {
      expect(screen.getByText("PIN activo")).toBeInTheDocument();
    });
    expect(screen.getByText("Estado físico del portón: no disponible")).toBeInTheDocument();
    expect(screen.getByText("Ventana de acceso: no disponible")).toBeInTheDocument();
  });

  it("usa el icono de ayuda (HelpCircle) y bordes ambar", async () => {
    const { container } = render(<DoorStatusIndicator />);
    notifyStatus({ doorState: null, windowMode: null });

    await waitFor(() => {
      const card = container.firstChild as HTMLElement;
      expect(card.className).toContain("amber");
    });
  });
});

describe("DoorStatusIndicator — estado inesperado", () => {
  it("no renderiza nada cuando el estado no coincide con ninguna prioridad", async () => {
    const { container } = render(<DoorStatusIndicator />);
    notifyStatus({ doorState: "UNKNOWN" } as Record<string, unknown>);

    await waitFor(() => {
      expect(container.firstChild).toBeNull();
    });
  });
});
