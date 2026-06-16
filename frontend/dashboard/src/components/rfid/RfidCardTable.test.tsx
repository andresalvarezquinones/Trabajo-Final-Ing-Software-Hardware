import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { RfidCardTable } from "./RfidCardTable";
import * as service from "@/services/rfid.service";
import type { RfidCardApiResponse } from "@/types/rfid.types";

vi.mock("@/services/rfid.service", () => ({
  getRfidCards: vi.fn(),
  deleteRfidCard: vi.fn(),
}));

const mockGetRfidCards = vi.mocked(service.getRfidCards);
const mockDeleteRfidCard = vi.mocked(service.deleteRfidCard);

const PAGE_0_CARDS = [
  {
    uid: "A1:B2:C3:D4:E5:F6",
    description: "Juan Pérez",
    active: true,
    createdAt: "2026-05-20T09:00:00Z",
  },
  {
    uid: "F6:E5:D4:C3:B2:A1",
    description: "María García",
    active: false,
    createdAt: "2026-05-20T09:05:00Z",
  },
];

const PAGE_1_CARDS = [
  {
    uid: "11:22:33:44:55:66",
    description: "Carlos López",
    active: true,
    createdAt: "2026-05-21T10:30:00Z",
  },
];

function makeResponse(
  overrides: Partial<RfidCardApiResponse> & {
    data?: typeof PAGE_0_CARDS;
    pagination?: { page: number; size: number; totalElements: number; totalPages: number };
  } = {}
): RfidCardApiResponse {
  return {
    data: overrides.data ?? PAGE_0_CARDS,
    error: null,
    pagination: overrides.pagination ?? {
      page: 0,
      size: 10,
      totalElements: 2,
      totalPages: 1,
    },
  };
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe("RfidCardTable — loading", () => {
  it("shows a spinner while loading", () => {
    mockGetRfidCards.mockReturnValue(new Promise(() => {}));

    render(<RfidCardTable />);

    expect(screen.getByText("Cargando tarjetas...")).toBeInTheDocument();
  });
});

describe("RfidCardTable — error", () => {
  it("shows an error message when the fetch fails", async () => {
    mockGetRfidCards.mockRejectedValue(new Error("Network error"));

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("Error al cargar tarjetas")).toBeInTheDocument();
    });

    expect(screen.getByText("Network error")).toBeInTheDocument();
  });
});

describe("RfidCardTable — empty", () => {
  it("shows a message when there are no cards", async () => {
    mockGetRfidCards.mockResolvedValue(
      makeResponse({
        data: [],
        pagination: { page: 0, size: 10, totalElements: 0, totalPages: 0 },
      })
    );

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("No hay tarjetas RFID registradas")).toBeInTheDocument();
    });
  });
});

describe("RfidCardTable — data", () => {
  it("renders the table header", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("Tarjetas RFID registradas")).toBeInTheDocument();
    });

    expect(screen.getByText("UID")).toBeInTheDocument();
    expect(screen.getByText("Descripción")).toBeInTheDocument();
    expect(screen.getByText("Estado")).toBeInTheDocument();
    expect(screen.getByText("Fecha de alta")).toBeInTheDocument();
    expect(screen.getByText("Acciones")).toBeInTheDocument();
  });

  it("renders card UIDs and descriptions", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("A1:B2:C3:D4:E5:F6")).toBeInTheDocument();
    });

    expect(screen.getByText("Juan Pérez")).toBeInTheDocument();
    expect(screen.getByText("María García")).toBeInTheDocument();
  });

  it("formats dates as DD/MM/YYYY", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getAllByText("20/05/2026")).toHaveLength(2);
    });
  });
});

describe("RfidCardTable — delete", () => {
  it("shows a delete confirmation banner when delete is clicked", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());
    mockDeleteRfidCard.mockResolvedValue({
      data: { message: "Tarjeta A1:B2:C3:D4:E5:F6 eliminada correctamente" },
      error: null,
      pagination: null,
    });

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("A1:B2:C3:D4:E5:F6")).toBeInTheDocument();
    });

    const deleteButtons = screen.getAllByRole("button", { name: /eliminar/i });
    await userEvent.setup().click(deleteButtons[0]);

    expect(screen.getByRole("button", { name: "Cancelar" })).toBeInTheDocument();
  });

  it("confirms deletion and removes the card", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());
    mockDeleteRfidCard.mockResolvedValue({
      data: { message: "Tarjeta A1:B2:C3:D4:E5:F6 eliminada correctamente" },
      error: null,
      pagination: null,
    });

    const onCardDeleted = vi.fn();
    render(<RfidCardTable onCardDeleted={onCardDeleted} />);

    await waitFor(() => {
      expect(screen.getByText("A1:B2:C3:D4:E5:F6")).toBeInTheDocument();
    });

    const user = userEvent.setup();
    const deleteButtons = screen.getAllByRole("button", { name: /eliminar/i });
    await user.click(deleteButtons[0]);

    const confirmButtons = screen.getAllByRole("button", { name: /^eliminar$/i });
    await user.click(confirmButtons[0]);

    await waitFor(() => {
      expect(mockDeleteRfidCard).toHaveBeenCalledWith("A1:B2:C3:D4:E5:F6");
      expect(onCardDeleted).toHaveBeenCalled();
    });
  });

  it("cancels deletion and hides the banner", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("A1:B2:C3:D4:E5:F6")).toBeInTheDocument();
    });

    const user = userEvent.setup();
    const deleteButtons = screen.getAllByRole("button", { name: /eliminar/i });
    await user.click(deleteButtons[0]);

    expect(screen.getByRole("button", { name: "Cancelar" })).toBeInTheDocument();

    await user.click(screen.getByText("Cancelar"));

    expect(screen.queryByRole("button", { name: "Cancelar" })).not.toBeInTheDocument();
  });
});

describe("RfidCardTable — pagination", () => {
  it("shows pagination info", async () => {
    mockGetRfidCards.mockResolvedValue(
      makeResponse({
        pagination: { page: 0, size: 10, totalElements: 12, totalPages: 2 },
      })
    );

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText(/Página 1 de 2/)).toBeInTheDocument();
    });

    expect(screen.getByText(/12 tarjetas/)).toBeInTheDocument();
  });

  it("disables the previous button on page 0", async () => {
    mockGetRfidCards.mockResolvedValue(makeResponse());

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("← Anterior")).toBeDisabled();
    });
  });

  it("navigates to the next page", async () => {
    mockGetRfidCards.mockResolvedValueOnce(
      makeResponse({
        data: PAGE_0_CARDS,
        pagination: { page: 0, size: 2, totalElements: 3, totalPages: 2 },
      })
    );

    const user = userEvent.setup();
    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("Juan Pérez")).toBeInTheDocument();
    });

    mockGetRfidCards.mockResolvedValueOnce(
      makeResponse({
        data: PAGE_1_CARDS,
        pagination: { page: 1, size: 2, totalElements: 3, totalPages: 2 },
      })
    );

    await user.click(screen.getByText("Siguiente →"));

    await waitFor(() => {
      expect(screen.getByText("Carlos López")).toBeInTheDocument();
    });
  });

  it("disables the next button on the last page", async () => {
    mockGetRfidCards.mockResolvedValueOnce(makeResponse());

    render(<RfidCardTable />);

    await waitFor(() => {
      expect(screen.getByText("Siguiente →")).toBeDisabled();
    });
  });
});
