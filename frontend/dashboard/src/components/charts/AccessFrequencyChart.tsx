"use client";

/**
 * Access frequency chart (Recharts).
 *
 * Displays a bar chart of access events over time intervals with a rolling
 * average line overlay. Data is received through props — this component does
 * NOT fetch data itself.
 *
 * States:
 *   - loading:  spinner with "Cargando frecuencia de accesos..."
 *   - error:    red error card with the error message
 *   - empty:    centered message when no intervals are returned
 *   - success:  Recharts BarChart + Line chart
 */

import {
  BarChart,
  Bar,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
  type TooltipContentProps,
} from "recharts";
import { Loader2 } from "lucide-react";
import type { AccessFrequencyWindow, IntervalData } from "@/types/analytics.types";

// ── Props ───────────────────────────────────────────────────────

export interface AccessFrequencyChartProps {
  data: IntervalData[];
  loading: boolean;
  error: string | null;
  /** Currently selected look-back window. */
  window: AccessFrequencyWindow;
  /** Called when the user selects a different window. */
  onWindowChange: (window: AccessFrequencyWindow) => void;
}

// ── Helpers ─────────────────────────────────────────────────────

/**
 * Formats an ISO-8601 timestamp to a short time string for the X axis.
 * Pattern: HH:mm  (e.g. "14:00", "14:15").
 */
function formatAxisTime(iso: string): string {
  const date = new Date(iso);
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");
  return `${hours}:${minutes}`;
}

/**
 * Formats an ISO-8601 timestamp to a full date-time string for the tooltip.
 * Pattern: DD/MM HH:mm  (e.g. "15/06 14:00").
 */
function formatTooltipTime(iso: string): string {
  const date = new Date(iso);
  const day = String(date.getDate()).padStart(2, "0");
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");
  return `${day}/${month} ${hours}:${minutes}`;
}

// ── Custom tooltip ──────────────────────────────────────────────

/**
 * Custom tooltip content that shows all interval metrics in a compact card.
 */
function ChartTooltip({ active, payload }: TooltipContentProps) {
  if (!active || !payload || payload.length === 0) return null;

  // The first payload entry has the original data
  const entry = payload[0]?.payload as IntervalData | undefined;
  if (!entry) return null;

  return (
    <div className="rounded-lg border border-gray-200 bg-white px-3 py-2 shadow-sm text-xs">
      <p className="mb-1 font-medium text-gray-900">{formatTooltipTime(entry.intervalStart)}</p>
      <dl className="space-y-0.5">
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">Total</dt>
          <dd className="font-medium text-gray-900">{entry.totalCount}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">Exitosos</dt>
          <dd className="font-medium text-green-700">{entry.successCount}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">Fallidos</dt>
          <dd className="font-medium text-red-700">{entry.failureCount}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">PIN</dt>
          <dd className="font-medium text-gray-900">{entry.pinCount}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">RFID</dt>
          <dd className="font-medium text-gray-900">{entry.rfidCount}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">Media móvil</dt>
          <dd className="font-medium text-indigo-600">{entry.rollingAverage}</dd>
        </div>
        <div className="flex justify-between gap-4">
          <dt className="text-gray-500">Tasa de éxito</dt>
          <dd className="font-medium text-gray-900">{Math.round(entry.successRate * 100)}%</dd>
        </div>
      </dl>
    </div>
  );
}

// ── Chart colors ────────────────────────────────────────────────

const SUCCESS_COLOR = "#16a34a"; // green-600
const FAILURE_COLOR = "#dc2626"; // red-600
const AVERAGE_COLOR = "#6366f1"; // indigo-500

// ── Window selector ─────────────────────────────────────────────

const WINDOW_OPTIONS: {
  value: AccessFrequencyWindow;
  label: string;
  ariaLabel: string;
}[] = [
  { value: "1H", label: "1H", ariaLabel: "Última hora" },
  { value: "6H", label: "6H", ariaLabel: "Últimas 6 horas" },
  { value: "24H", label: "24H", ariaLabel: "Últimas 24 horas" },
];

/**
 * Small button group that lets the user choose the look-back window.
 */
function WindowSelector({
  value,
  onChange,
}: {
  value: AccessFrequencyWindow;
  onChange: (w: AccessFrequencyWindow) => void;
}) {
  return (
    <div className="flex gap-1" role="group" aria-label="Ventana de tiempo">
      {WINDOW_OPTIONS.map((opt) => {
        const isActive = value === opt.value;
        return (
          <button
            key={opt.value}
            type="button"
            onClick={() => onChange(opt.value)}
            aria-label={opt.ariaLabel}
            aria-pressed={isActive}
            className={`rounded px-2 py-1 text-xs font-medium transition-colors ${
              isActive ? "bg-gray-900 text-white" : "bg-gray-100 text-gray-600 hover:bg-gray-200"
            }`}
          >
            {opt.label}
          </button>
        );
      })}
    </div>
  );
}

// ── Card header ─────────────────────────────────────────────────

/**
 * Shared card header with title and window selector.
 * Rendered in all states so the user can always change the window.
 */
function ChartHeader({
  window,
  onWindowChange,
}: {
  window: AccessFrequencyWindow;
  onWindowChange: (w: AccessFrequencyWindow) => void;
}) {
  return (
    <div className="flex items-center justify-between border-b border-gray-200 px-4 py-3">
      <h3 className="text-sm font-semibold text-gray-900">Frecuencia de Accesos</h3>
      <WindowSelector value={window} onChange={onWindowChange} />
    </div>
  );
}

// ── Component ───────────────────────────────────────────────────

export function AccessFrequencyChart({
  data,
  loading,
  error,
  window,
  onWindowChange,
}: AccessFrequencyChartProps) {
  return (
    <div className="rounded-lg border border-gray-200">
      <ChartHeader window={window} onWindowChange={onWindowChange} />

      {/* ── Loading body ── */}
      {loading && (
        <div className="flex items-center justify-center p-8">
          <Loader2 className="h-5 w-5 animate-spin text-gray-400" />
          <span className="ml-2 text-sm text-gray-500">Cargando frecuencia de accesos...</span>
        </div>
      )}

      {/* ── Error body ── */}
      {!loading && error && (
        <div className="m-4 rounded-lg border border-red-200 bg-red-50 p-4">
          <p className="text-sm font-medium text-red-800">Error al cargar frecuencia de accesos</p>
          <p className="mt-1 text-xs text-red-600">{error}</p>
        </div>
      )}

      {/* ── Empty body ── */}
      {!loading && !error && data.length === 0 && (
        <div className="bg-gray-50 p-8 text-center">
          <p className="text-sm text-gray-500">
            No hay datos de frecuencia de accesos en el período seleccionado
          </p>
        </div>
      )}

      {/* ── Success body ── */}
      {!loading && !error && data.length > 0 && (
        <div className="p-4">
          <ResponsiveContainer width="100%" height={300}>
            <BarChart data={data} margin={{ top: 4, right: 8, left: -8, bottom: 4 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
              <XAxis
                dataKey="intervalStart"
                tickFormatter={formatAxisTime}
                tick={{ fontSize: 12, fill: "#6b7280" }}
                axisLine={{ stroke: "#d1d5db" }}
                tickLine={false}
              />
              <YAxis
                tick={{ fontSize: 12, fill: "#6b7280" }}
                axisLine={{ stroke: "#d1d5db" }}
                tickLine={false}
                allowDecimals={false}
              />
              <Tooltip content={ChartTooltip} />
              <Legend wrapperStyle={{ fontSize: 12, paddingTop: 8 }} />
              <Bar
                dataKey="successCount"
                name="Exitosos"
                stackId="a"
                fill={SUCCESS_COLOR}
                radius={[0, 0, 0, 0]}
              />
              <Bar
                dataKey="failureCount"
                name="Fallidos"
                stackId="a"
                fill={FAILURE_COLOR}
                radius={[0, 0, 0, 0]}
              />
              <Line
                dataKey="rollingAverage"
                name="Media móvil"
                type="monotone"
                stroke={AVERAGE_COLOR}
                strokeWidth={2}
                dot={{ r: 3, fill: AVERAGE_COLOR }}
                activeDot={{ r: 5 }}
              />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
