import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { AccessFrequencyChart } from "./AccessFrequencyChart";
import type { IntervalData } from "@/types/analytics.types";

// ── Mock Recharts ───────────────────────────────────────────────
// Recharts uses jsdom-incompatible SVG APIs. Mock the components that
// the chart renders so tests can verify props and structure.
vi.mock("recharts", () => {
  const MockResponsiveContainer = ({
    children,
    ...props
  }: {
    children: React.ReactNode;
    width: string;
    height: number;
  }) => (
    <div data-testid="responsive-container" data-width={props.width} data-height={props.height}>
      {children}
    </div>
  );

  const MockBarChart = ({ children, data }: { children: React.ReactNode; data: unknown[] }) => (
    <div data-testid="bar-chart" data-items={data.length}>
      {children}
    </div>
  );

  const MockBar = ({ dataKey, name }: { dataKey: string; name: string }) => (
    <div data-testid={`bar-${dataKey}`} data-name={name} />
  );

  const MockLine = ({ dataKey, name }: { dataKey: string; name: string }) => (
    <div data-testid={`line-${dataKey}`} data-name={name} />
  );

  const MockXAxis = ({ dataKey }: { dataKey: string }) => (
    <div data-testid="x-axis" data-datakey={dataKey} />
  );

  const MockYAxis = () => <div data-testid="y-axis" />;

  const MockCartesianGrid = () => <div data-testid="cartesian-grid" />;

  const MockTooltip = () => <div data-testid="tooltip" />;

  const MockLegend = (props: Record<string, unknown>) => (
    <div data-testid="legend" data-props={JSON.stringify(props)} />
  );

  return {
    ResponsiveContainer: MockResponsiveContainer,
    BarChart: MockBarChart,
    Bar: MockBar,
    Line: MockLine,
    XAxis: MockXAxis,
    YAxis: MockYAxis,
    CartesianGrid: MockCartesianGrid,
    Tooltip: MockTooltip,
    Legend: MockLegend,
  };
});

// ── Test data ───────────────────────────────────────────────────

const SAMPLE_INTERVALS: IntervalData[] = [
  {
    intervalStart: "2026-06-15T14:00:00Z",
    totalCount: 5,
    successCount: 4,
    failureCount: 1,
    pinCount: 3,
    rfidCount: 2,
    rollingAverage: 5.0,
    successRate: 0.8,
  },
  {
    intervalStart: "2026-06-15T14:15:00Z",
    totalCount: 3,
    successCount: 3,
    failureCount: 0,
    pinCount: 2,
    rfidCount: 1,
    rollingAverage: 4.0,
    successRate: 1.0,
  },
  {
    intervalStart: "2026-06-15T14:30:00Z",
    totalCount: 8,
    successCount: 5,
    failureCount: 3,
    pinCount: 6,
    rfidCount: 2,
    rollingAverage: 5.33,
    successRate: 0.625,
  },
];

// ── Loading state ───────────────────────────────────────────────
describe("AccessFrequencyChart — loading", () => {
  it("shows spinner and loading message", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={true}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByText("Cargando frecuencia de accesos...")).toBeInTheDocument();
  });
});

// ── Error state ─────────────────────────────────────────────────
describe("AccessFrequencyChart — error", () => {
  it("shows error message", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error="Failed to fetch access frequency: 500"
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByText("Error al cargar frecuencia de accesos")).toBeInTheDocument();
    expect(screen.getByText("Failed to fetch access frequency: 500")).toBeInTheDocument();
  });
});

// ── Empty state ─────────────────────────────────────────────────
describe("AccessFrequencyChart — empty", () => {
  it("shows empty message when intervals array is empty", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="1H"
        onWindowChange={vi.fn()}
      />
    );

    expect(
      screen.getByText("No hay datos de frecuencia de accesos en el período seleccionado")
    ).toBeInTheDocument();
  });
});

// ── Success state ───────────────────────────────────────────────
describe("AccessFrequencyChart — success", () => {
  beforeEach(() => {
    render(
      <AccessFrequencyChart
        data={SAMPLE_INTERVALS}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );
  });

  it("renders the section title", () => {
    expect(screen.getByText("Frecuencia de Accesos")).toBeInTheDocument();
  });

  it("renders the chart container", () => {
    const container = screen.getByTestId("responsive-container");
    expect(container).toBeInTheDocument();
    expect(container).toHaveAttribute("data-width", "100%");
    expect(container).toHaveAttribute("data-height", "300");
  });

  it("passes the correct number of data items to BarChart", () => {
    const chart = screen.getByTestId("bar-chart");
    expect(chart).toHaveAttribute("data-items", "3");
  });

  it("renders stacked bars for success and failure counts", () => {
    expect(screen.getByTestId("bar-successCount")).toBeInTheDocument();
    expect(screen.getByTestId("bar-failureCount")).toBeInTheDocument();
  });

  it("renders a line for the rolling average", () => {
    const line = screen.getByTestId("line-rollingAverage");
    expect(line).toBeInTheDocument();
    expect(line).toHaveAttribute("data-name", "Media móvil");
  });

  it("renders XAxis with intervalStart as dataKey", () => {
    const xAxis = screen.getByTestId("x-axis");
    expect(xAxis).toHaveAttribute("data-datakey", "intervalStart");
  });

  it("renders tooltip and legend", () => {
    expect(screen.getByTestId("tooltip")).toBeInTheDocument();
    expect(screen.getByTestId("legend")).toBeInTheDocument();
  });
});

// ── Data flow verification ──────────────────────────────────────
describe("AccessFrequencyChart — data flow", () => {
  it("renders with a single interval item", () => {
    const singleItem: IntervalData[] = [
      {
        intervalStart: "2026-06-15T10:00:00Z",
        totalCount: 1,
        successCount: 1,
        failureCount: 0,
        pinCount: 1,
        rfidCount: 0,
        rollingAverage: 1.0,
        successRate: 1.0,
      },
    ];

    render(
      <AccessFrequencyChart
        data={singleItem}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByTestId("bar-chart")).toHaveAttribute("data-items", "1");
    expect(screen.getByText("Frecuencia de Accesos")).toBeInTheDocument();
  });

  it("renders with many intervals", () => {
    const manyItems: IntervalData[] = Array.from({ length: 10 }, (_, i) => ({
      intervalStart: `2026-06-15T${String(10 + i).padStart(2, "0")}:00:00Z`,
      totalCount: i + 1,
      successCount: i,
      failureCount: 1,
      pinCount: i,
      rfidCount: 1,
      rollingAverage: i + 0.5,
      successRate: i / (i + 1),
    }));

    render(
      <AccessFrequencyChart
        data={manyItems}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    const chart = screen.getByTestId("bar-chart");
    expect(chart).toHaveAttribute("data-items", "10");
  });
});

// ── Window selector ────────────────────────────────────────────
describe("AccessFrequencyChart — window selector", () => {
  it("renders all three window options", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByRole("button", { name: "Última hora" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Últimas 6 horas" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Últimas 24 horas" })).toBeInTheDocument();
  });

  it("marks the 24H button as active when window is 24H", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    const button = screen.getByRole("button", { name: "Últimas 24 horas" });
    expect(button).toHaveAttribute("aria-pressed", "true");
  });

  it("marks the 1H button as active when window is 1H", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="1H"
        onWindowChange={vi.fn()}
      />
    );

    const button = screen.getByRole("button", { name: "Última hora" });
    expect(button).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByRole("button", { name: "Últimas 24 horas" })).toHaveAttribute(
      "aria-pressed",
      "false"
    );
  });

  it("calls onWindowChange with 1H when 1H button is clicked", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={onChange}
      />
    );

    await user.click(screen.getByRole("button", { name: "Última hora" }));
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange).toHaveBeenCalledWith("1H");
  });

  it("calls onWindowChange with 6H when 6H button is clicked", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={onChange}
      />
    );

    await user.click(screen.getByRole("button", { name: "Últimas 6 horas" }));
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange).toHaveBeenCalledWith("6H");
  });

  it("calls onWindowChange with 24H when 24H button is clicked", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="1H"
        onWindowChange={onChange}
      />
    );

    await user.click(screen.getByRole("button", { name: "Últimas 24 horas" }));
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange).toHaveBeenCalledWith("24H");
  });

  it("still shows the window selector in loading state", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={true}
        error={null}
        window="6H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByRole("button", { name: "Últimas 6 horas" })).toHaveAttribute(
      "aria-pressed",
      "true"
    );
    expect(screen.getByText("Cargando frecuencia de accesos...")).toBeInTheDocument();
  });

  it("still shows the window selector in empty state", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="1H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByRole("button", { name: "Última hora" })).toHaveAttribute(
      "aria-pressed",
      "true"
    );
    expect(
      screen.getByText("No hay datos de frecuencia de accesos en el período seleccionado")
    ).toBeInTheDocument();
  });

  it("still shows the window selector in error state", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error="Network error"
        window="6H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByRole("button", { name: "Últimas 6 horas" })).toHaveAttribute(
      "aria-pressed",
      "true"
    );
    expect(screen.getByText("Error al cargar frecuencia de accesos")).toBeInTheDocument();
  });

  it("header and title render in empty state with window selected", () => {
    render(
      <AccessFrequencyChart
        data={[]}
        loading={false}
        error={null}
        window="24H"
        onWindowChange={vi.fn()}
      />
    );

    expect(screen.getByText("Frecuencia de Accesos")).toBeInTheDocument();
  });
});
