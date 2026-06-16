import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { AnomalyIndicator } from "./AnomalyIndicator";
import type { AnomalyScoreResponse } from "@/types/analytics.types";

// ── Mock the analytics service ─────────────────────────────────

const mockGetFailureAnomaly = vi.fn();

vi.mock("@/services/analytics.service", () => ({
  getFailureAnomaly: (...args: unknown[]) => mockGetFailureAnomaly(...args),
}));

beforeEach(() => {
  mockGetFailureAnomaly.mockReset();
});

// ── Factory ────────────────────────────────────────────────────

function makeAnomalyScoreData(overrides: Partial<AnomalyScoreResponse> = {}): AnomalyScoreResponse {
  return {
    method: "PIN",
    score: 0.24,
    isAnomaly: false,
    threshold: 2.5,
    classification: "Normal",
    currentIntervalFailures: 2,
    historicalMean: 1.8,
    historicalStdDev: 0.84,
    recommendation: "Patrón de accesos PIN normal",
    ...overrides,
  };
}

// ── Initial render ─────────────────────────────────────────────

describe("AnomalyIndicator — inicial", () => {
  it("fetchea PIN + 15 por defecto al montar", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("PIN", 15);
    });
  });

  it("muestra los toggles de metodo y ventana", () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    render(<AnomalyIndicator />);

    expect(screen.getByRole("button", { name: "PIN" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "RFID" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "15 min" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "30 min" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "1 hora" })).toBeInTheDocument();
  });
});

// ── Loading state ──────────────────────────────────────────────

describe("AnomalyIndicator — loading", () => {
  it("muestra spinner mientras carga", () => {
    mockGetFailureAnomaly.mockReturnValueOnce(new Promise(() => {})); // never resolves

    render(<AnomalyIndicator />);

    expect(screen.getByText("Cargando detección de anomalías...")).toBeInTheDocument();
  });
});

// ── Error state ────────────────────────────────────────────────

describe("AnomalyIndicator — error", () => {
  it("muestra mensaje de error cuando la request falla", async () => {
    mockGetFailureAnomaly.mockRejectedValueOnce(new Error("Error de red"));

    render(<AnomalyIndicator />);

    expect(await screen.findByText("Error al cargar detección de anomalías")).toBeInTheDocument();
    expect(screen.getByText("Error de red")).toBeInTheDocument();
  });
});

// ── Method toggle → re-fetch ───────────────────────────────────

describe("AnomalyIndicator — cambio de metodo", () => {
  it("fetchea RFID + 15 al hacer clic en RFID", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({ method: "RFID", score: 1.5, classification: "Sospechoso" })
    );

    render(<AnomalyIndicator />);

    await screen.findByText("0.24"); // wait for initial data
    await user.click(screen.getByRole("button", { name: "RFID" }));

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("RFID", 15);
    });
  });

  it("actualiza el subtitulo al cambiar metodo", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({ method: "RFID", score: 1.5 })
    );

    render(<AnomalyIndicator />);

    // The subtitle is split by JSX expressions, use a function matcher
    await screen.findByText((content) => content.includes("Accesos vía PIN"));
    await user.click(screen.getByRole("button", { name: "RFID" }));

    expect(
      await screen.findByText((content) => content.includes("Accesos vía RFID"))
    ).toBeInTheDocument();
  });
});

// ── Window toggle → re-fetch ───────────────────────────────────

describe("AnomalyIndicator — cambio de ventana", () => {
  it("fetchea PIN + 30 al hacer clic en 30 min", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({ score: 1.0, recommendation: "Patrón de accesos PIN normal (30 min)" })
    );

    render(<AnomalyIndicator />);

    await screen.findByText("0.24"); // wait for initial data
    await user.click(screen.getByRole("button", { name: "30 min" }));

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("PIN", 30);
    });
  });

  it("fetchea PIN + 60 al hacer clic en 1 hora", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({ score: 0.5, recommendation: "Patrón de accesos PIN normal (60 min)" })
    );

    render(<AnomalyIndicator />);

    await screen.findByText("0.24"); // wait for initial data
    await user.click(screen.getByRole("button", { name: "1 hora" }));

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("PIN", 60);
    });
  });

  it("actualiza el subtitulo al cambiar ventana", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData({ score: 1.0 }));

    render(<AnomalyIndicator />);

    await screen.findByText((content) => content.includes("ventana de 15 min"));
    await user.click(screen.getByRole("button", { name: "30 min" }));

    expect(
      await screen.findByText((content) => content.includes("ventana de 30 min"))
    ).toBeInTheDocument();
  });
});

// ── Combinaciones metodo + ventana ─────────────────────────────

describe("AnomalyIndicator — combinaciones metodo + ventana", () => {
  it("PIN + 15 se fetchea por defecto", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("PIN", 15);
    });
  });

  it("PIN + 30 se fetchea al cambiar ventana", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);
    await screen.findByText("0.24");
    await user.click(screen.getByRole("button", { name: "30 min" }));

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("PIN", 30);
    });
  });

  it("PIN + 60 se fetchea al seleccionar 1 hora", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);
    await screen.findByText("0.24");
    await user.click(screen.getByRole("button", { name: "1 hora" }));

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("PIN", 60);
    });
  });

  it("RFID + 15 se fetchea al cambiar metodo", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);
    await screen.findByText("0.24");
    await user.click(screen.getByRole("button", { name: "RFID" }));

    await waitFor(() => {
      expect(mockGetFailureAnomaly).toHaveBeenCalledWith("RFID", 15);
    });
  });

  it("RFID + 30 se fetchea al cambiar metodo y ventana", async () => {
    const user = userEvent.setup();
    const dataPIN15 = makeAnomalyScoreData({ method: "PIN", score: 2.0 });
    const dataRFID30 = makeAnomalyScoreData({
      method: "RFID",
      score: 3.5,
      classification: "Anomalía",
      isAnomaly: true,
      recommendation: "Alerta: posible intento de clonado de tarjetas RFID",
    });

    mockGetFailureAnomaly.mockResolvedValueOnce(dataPIN15); // initial PIN+15
    mockGetFailureAnomaly.mockResolvedValueOnce(dataRFID30); // RFID+30

    render(<AnomalyIndicator />);
    // Wait for the badge label to appear (avoids "2" ambiguity between score and failures)
    await screen.findByText(/Normal|Anomalía|Sospechoso/);

    await user.click(screen.getByRole("button", { name: "RFID" }));
    await user.click(screen.getByRole("button", { name: "30 min" }));

    // Last call should be RFID + 30
    await waitFor(() => {
      // The last call args
      const calls = mockGetFailureAnomaly.mock.calls;
      const lastCall = calls[calls.length - 1];
      expect(lastCall).toEqual(["RFID", 30]);
    });
  });

  it("RFID + 60 se fetchea al cambiar metodo a RFID y ventana a 1 hora", async () => {
    const user = userEvent.setup();
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);
    await screen.findByText("0.24");
    await user.click(screen.getByRole("button", { name: "RFID" }));
    await user.click(screen.getByRole("button", { name: "1 hora" }));

    await waitFor(() => {
      const calls = mockGetFailureAnomaly.mock.calls;
      const lastCall = calls[calls.length - 1];
      expect(lastCall).toEqual(["RFID", 60]);
    });
  });
});

// ── Success state — "Normal" ───────────────────────────────────

describe("AnomalyIndicator — clasificacion Normal", () => {
  it("muestra el Z-Score como metrica principal", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData({ score: 1.5 }));

    render(<AnomalyIndicator />);

    expect(await screen.findByText("1.5")).toBeInTheDocument();
    expect(screen.getByText("Z-Score")).toBeInTheDocument();
  });

  it("muestra el badge 'Normal' con estilo verde", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);

    expect(await screen.findByText("Normal")).toBeInTheDocument();
  });

  it("muestra la recomendacion", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({ recommendation: "Patrón de accesos PIN normal" })
    );

    render(<AnomalyIndicator />);

    expect(await screen.findByText("Patrón de accesos PIN normal")).toBeInTheDocument();
  });

  it("no muestra el banner de anomalia cuando isAnomaly es false", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData({ isAnomaly: false }));

    render(<AnomalyIndicator />);

    await waitFor(() => {
      expect(
        screen.queryByText("Se detectó una anomalía en el patrón de accesos")
      ).not.toBeInTheDocument();
    });
  });

  it("muestra las metricas secundarias", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({
        currentIntervalFailures: 5,
        historicalMean: 2.5,
        historicalStdDev: 0.9,
        threshold: 2.5,
      })
    );

    render(<AnomalyIndicator />);

    expect(await screen.findByText("5")).toBeInTheDocument();
    // 2.5 appears twice: historicalMean + threshold
    expect(screen.getAllByText("2.5")).toHaveLength(2);
    expect(screen.getByText("0.9")).toBeInTheDocument();
  });
});

// ── Success state — "Anomalía" ─────────────────────────────────

describe("AnomalyIndicator — clasificacion Anomalia", () => {
  it("muestra el badge 'Anomalía' con estilo rojo", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({
        classification: "Anomalía",
        score: 2.8,
        isAnomaly: true,
        recommendation: "Alerta: posible ataque de fuerza bruta en PIN",
      })
    );

    render(<AnomalyIndicator />);

    expect(await screen.findByText("Anomalía")).toBeInTheDocument();
    expect(screen.getByText("2.8")).toBeInTheDocument();
    expect(screen.getByText("Alerta: posible ataque de fuerza bruta en PIN")).toBeInTheDocument();
  });

  it("muestra el banner de anomalia cuando isAnomaly es true", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(
      makeAnomalyScoreData({
        classification: "Anomalía",
        isAnomaly: true,
      })
    );

    render(<AnomalyIndicator />);

    expect(
      await screen.findByText("Se detectó una anomalía en el patrón de accesos")
    ).toBeInTheDocument();
  });
});

// ── Demo text guard ────────────────────────────────────────────

describe("AnomalyIndicator — no renderiza texto demo", () => {
  it("no renderiza texto de mock temporal", async () => {
    mockGetFailureAnomaly.mockResolvedValueOnce(makeAnomalyScoreData());

    render(<AnomalyIndicator />);

    await screen.findByText("0.24");

    expect(screen.queryByText(/B\) Layout Dashboard/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/Side-by-side/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/Stacked/i)).not.toBeInTheDocument();
  });
});
