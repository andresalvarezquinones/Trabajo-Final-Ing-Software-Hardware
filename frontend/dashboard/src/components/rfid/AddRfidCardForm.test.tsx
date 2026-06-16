import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { AddRfidCardForm } from "./AddRfidCardForm";
import * as service from "@/services/rfid.service";
import type { RfidCardCreateResponse } from "@/types/rfid.types";

vi.mock("@/services/rfid.service", () => ({
  addRfidCard: vi.fn(),
}));

const mockAddRfidCard = vi.mocked(service.addRfidCard);

function makeCreateResponse(overrides?: Partial<RfidCardCreateResponse>): RfidCardCreateResponse {
  return {
    data: {
      uid: "AA:BB:CC:DD:EE:FF",
      description: "Test User",
      active: true,
      createdAt: new Date().toISOString(),
    },
    error: null,
    pagination: null,
    ...overrides,
  };
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe("AddRfidCardForm", () => {
  it("renders the form title and input fields", () => {
    render(<AddRfidCardForm />);

    expect(screen.getByText("Agregar nueva tarjeta")).toBeInTheDocument();
    expect(screen.getByLabelText("UID de la tarjeta")).toBeInTheDocument();
    expect(screen.getByLabelText("Descripción / Dueño")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /agregar/i })).toBeInTheDocument();
  });

  it("shows a validation error when UID is missing", async () => {
    const user = userEvent.setup();
    render(<AddRfidCardForm />);

    await user.click(screen.getByRole("button", { name: /agregar/i }));

    expect(screen.getByText("El UID de la tarjeta es obligatorio")).toBeInTheDocument();
    expect(mockAddRfidCard).not.toHaveBeenCalled();
  });

  it("shows a validation error when description is missing", async () => {
    const user = userEvent.setup();
    render(<AddRfidCardForm />);

    await user.type(screen.getByLabelText("UID de la tarjeta"), "AA:BB:CC:DD:EE:FF");
    await user.click(screen.getByRole("button", { name: /agregar/i }));

    expect(
      screen.getByText("La descripción o nombre del dueño es obligatorio")
    ).toBeInTheDocument();
    expect(mockAddRfidCard).not.toHaveBeenCalled();
  });

  it("calls addRfidCard and shows success on valid submission", async () => {
    const user = userEvent.setup();
    const onCardAdded = vi.fn();
    const response = makeCreateResponse({
      data: {
        uid: "AA:BB:CC:DD:EE:FF",
        description: "Ana Martínez",
        active: true,
        createdAt: "2026-06-01T12:00:00Z",
      },
    });
    mockAddRfidCard.mockResolvedValue(response);

    render(<AddRfidCardForm onCardAdded={onCardAdded} />);

    await user.type(screen.getByLabelText("UID de la tarjeta"), "AA:BB:CC:DD:EE:FF");
    await user.type(screen.getByLabelText("Descripción / Dueño"), "Ana Martínez");
    await user.click(screen.getByRole("button", { name: /agregar/i }));

    await waitFor(() => {
      expect(
        screen.getByText("Tarjeta AA:BB:CC:DD:EE:FF agregada correctamente")
      ).toBeInTheDocument();
    });

    expect(mockAddRfidCard).toHaveBeenCalledWith({
      uid: "AA:BB:CC:DD:EE:FF",
      description: "Ana Martínez",
      active: true,
    });
    expect(onCardAdded).toHaveBeenCalledOnce();
  });

  it("shows an error message when the service throws", async () => {
    const user = userEvent.setup();
    mockAddRfidCard.mockRejectedValue(
      new Error("Ya existe una tarjeta con el UID AA:BB:CC:DD:EE:FF")
    );

    render(<AddRfidCardForm />);

    await user.type(screen.getByLabelText("UID de la tarjeta"), "AA:BB:CC:DD:EE:FF");
    await user.type(screen.getByLabelText("Descripción / Dueño"), "Ana Martínez");
    await user.click(screen.getByRole("button", { name: /agregar/i }));

    await waitFor(() => {
      expect(
        screen.getByText("Ya existe una tarjeta con el UID AA:BB:CC:DD:EE:FF")
      ).toBeInTheDocument();
    });
  });

  it("disables the submit button while loading", async () => {
    const user = userEvent.setup();
    mockAddRfidCard.mockReturnValue(new Promise(() => {}));

    render(<AddRfidCardForm />);

    await user.type(screen.getByLabelText("UID de la tarjeta"), "AA:BB:CC:DD:EE:FF");
    await user.type(screen.getByLabelText("Descripción / Dueño"), "Ana Martínez");
    await user.click(screen.getByRole("button", { name: /agregar/i }));

    await waitFor(() => {
      expect(screen.getByRole("button", { name: /agregando/i })).toBeDisabled();
    });
  });
});
