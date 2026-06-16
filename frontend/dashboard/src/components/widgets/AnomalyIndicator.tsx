"use client";

/**
 * @file Self-fetching anomaly indicator widget with PIN/RFID toggle and
 *       window selector (15 / 30 / 60 minutes).
 *
 * Fetches GET /api/analytics/failure-anomaly?method=<M>&windowMinutes=<W>
 * whenever the method or window changes.
 */

import { useCallback, useEffect, useRef, useState } from "react";
import { Activity, AlertCircle, AlertTriangle, Loader2, ShieldCheck } from "lucide-react";
import { cn } from "@/lib/utils";
import { getFailureAnomaly } from "@/services/analytics.service";
import type { AnomalyClassification, AnomalyScoreResponse } from "@/types/analytics.types";

// ── Types ──────────────────────────────────────────────────────

type MethodToggle = "PIN" | "RFID";
type WindowMinutes = 15 | 30 | 60;

const WINDOW_OPTIONS: { label: string; value: WindowMinutes }[] = [
  { label: "15 min", value: 15 },
  { label: "30 min", value: 30 },
  { label: "1 hora", value: 60 },
];

// ── Sub-component: Segmented control ───────────────────────────

function SegmentedControl<T extends string | number>({
  options,
  selected,
  onSelect,
}: {
  options: { label: string; value: T }[];
  selected: T;
  onSelect: (v: T) => void;
}) {
  return (
    <div className="flex items-center gap-1 rounded-md bg-gray-100 p-0.5">
      {options.map((opt) => (
        <button
          key={opt.value}
          type="button"
          onClick={() => onSelect(opt.value)}
          className={cn(
            "cursor-pointer rounded px-2.5 py-0.5 text-xs font-medium transition-colors",
            selected === opt.value
              ? "bg-white text-gray-900 shadow-sm"
              : "text-gray-500 hover:text-gray-700"
          )}
        >
          {opt.label}
        </button>
      ))}
    </div>
  );
}

// ── Helpers ────────────────────────────────────────────────────

function statusStyles(classification: AnomalyClassification): {
  border: string;
  bg: string;
  badgeBg: string;
  badgeText: string;
  iconBg: string;
  Icon: React.ComponentType<{ className?: string }>;
} {
  switch (classification) {
    case "Normal":
      return {
        border: "border-green-200",
        bg: "bg-green-50",
        badgeBg: "bg-green-100",
        badgeText: "text-green-800",
        iconBg: "bg-green-100",
        Icon: ShieldCheck,
      };
    case "Sospechoso":
      return {
        border: "border-amber-200",
        bg: "bg-amber-50",
        badgeBg: "bg-amber-100",
        badgeText: "text-amber-800",
        iconBg: "bg-amber-100",
        Icon: AlertTriangle,
      };
    case "Anomalía":
      return {
        border: "border-red-200",
        bg: "bg-red-50",
        badgeBg: "bg-red-100",
        badgeText: "text-red-800",
        iconBg: "bg-red-100",
        Icon: AlertCircle,
      };
  }
}

function windowLabel(minutes: WindowMinutes): string {
  return minutes === 60 ? "1 hora" : `${minutes} min`;
}

// ── Component ──────────────────────────────────────────────────

export function AnomalyIndicator() {
  const [selectedMethod, setSelectedMethod] = useState<MethodToggle>("PIN");
  const [selectedWindow, setSelectedWindow] = useState<WindowMinutes>(15);

  const [data, setData] = useState<AnomalyScoreResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const mountedRef = useRef(true);
  const initialLoadRef = useRef(true);

  const fetchData = useCallback(async (method: MethodToggle, windowMin: WindowMinutes) => {
    if (initialLoadRef.current) setLoading(true);
    setError(null);
    try {
      const result = await getFailureAnomaly(method, windowMin);
      if (!mountedRef.current) return;
      setData(result);
    } catch (err) {
      if (!mountedRef.current) return;
      setError(err instanceof Error ? err.message : "Error al cargar detección de anomalías");
    } finally {
      if (mountedRef.current) {
        setLoading(false);
        initialLoadRef.current = false;
      }
    }
  }, []);

  useEffect(() => {
    mountedRef.current = true;

    const poll = () => fetchData(selectedMethod, selectedWindow);

    // Immediate first fetch
    poll();

    // Then every 5 seconds
    const interval = setInterval(poll, 5000);

    return () => {
      mountedRef.current = false;
      clearInterval(interval);
    };
  }, [selectedMethod, selectedWindow, fetchData]);

  // ── Loading state ──
  if (loading) {
    return (
      <div className="rounded-lg border border-gray-200">
        <CardHeader
          method={selectedMethod}
          window={selectedWindow}
          onMethodChange={setSelectedMethod}
          onWindowChange={setSelectedWindow}
        />
        <div className="flex items-center justify-center p-8">
          <Loader2 className="h-5 w-5 animate-spin text-gray-400" />
          <span className="ml-2 text-sm text-gray-500">Cargando detección de anomalías...</span>
        </div>
      </div>
    );
  }

  // ── Error state ──
  if (error) {
    return (
      <div className="rounded-lg border border-red-200">
        <CardHeader
          method={selectedMethod}
          window={selectedWindow}
          onMethodChange={setSelectedMethod}
          onWindowChange={setSelectedWindow}
        />
        <div className="bg-red-50 p-4">
          <p className="text-sm font-medium text-red-800">Error al cargar detección de anomalías</p>
          <p className="mt-1 text-xs text-red-600">{error}</p>
        </div>
      </div>
    );
  }

  // ── Empty / not-available state ──
  if (!data) {
    return (
      <div className="rounded-lg border border-gray-200">
        <CardHeader
          method={selectedMethod}
          window={selectedWindow}
          onMethodChange={setSelectedMethod}
          onWindowChange={setSelectedWindow}
        />
        <div className="p-8 text-center">
          <Activity className="mx-auto h-8 w-8 text-gray-300" />
          <p className="mt-2 text-sm text-gray-500">Detección de anomalías — no disponible</p>
        </div>
      </div>
    );
  }

  // ── Success state ──
  const { border, bg, badgeBg, badgeText, iconBg, Icon } = statusStyles(data.classification);

  return (
    <div className={cn("rounded-lg border", border)}>
      <CardHeader
        method={selectedMethod}
        window={selectedWindow}
        onMethodChange={setSelectedMethod}
        onWindowChange={setSelectedWindow}
      />
      <div className={cn("px-5 pb-5", bg)}>
        {/* Header: icon + title + badge */}
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-3">
            <div className={cn("flex h-10 w-10 items-center justify-center rounded-full", iconBg)}>
              <Icon className={cn("h-5 w-5", badgeText)} />
            </div>
            <div>
              <p className="text-sm font-semibold text-gray-900">Detección de anomalías</p>
              <p className="text-xs text-gray-500">
                Accesos vía {selectedMethod} — ventana de {windowLabel(selectedWindow)}
              </p>
            </div>
          </div>
          <span
            className={cn(
              "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium",
              badgeBg,
              badgeText
            )}
          >
            {data.classification}
          </span>
        </div>

        {/* Main metric: Z-Score */}
        <div className="mt-5 flex items-baseline gap-1.5">
          <span className="text-4xl font-bold tracking-tight text-gray-900">{data.score}</span>
          <span className="text-sm text-gray-500">Z-Score</span>
        </div>

        {/* Recommendation */}
        <p className="mt-2 text-sm text-gray-600">{data.recommendation}</p>

        {/* Secondary metrics grid */}
        <div className="mt-5 grid grid-cols-2 gap-4 border-t border-gray-200 pt-4">
          <div>
            <p className="text-xs text-gray-500">Fallos actuales</p>
            <p className="mt-0.5 text-sm font-medium text-gray-900">
              {data.currentIntervalFailures}
            </p>
          </div>
          <div>
            <p className="text-xs text-gray-500">Media histórica</p>
            <p className="mt-0.5 text-sm font-medium text-gray-900">{data.historicalMean}</p>
          </div>
          <div>
            <p className="text-xs text-gray-500">Desv. estándar</p>
            <p className="mt-0.5 text-sm font-medium text-gray-900">{data.historicalStdDev}</p>
          </div>
          <div>
            <p className="text-xs text-gray-500">Umbral</p>
            <p className="mt-0.5 text-sm font-medium text-gray-900">{data.threshold}</p>
          </div>
        </div>

        {/* isAnomaly flag */}
        {data.isAnomaly && (
          <div className="mt-3 flex items-center gap-1.5 rounded-md bg-red-100 px-3 py-2">
            <AlertCircle className="h-4 w-4 text-red-600" />
            <span className="text-xs font-medium text-red-700">
              Se detectó una anomalía en el patrón de accesos
            </span>
          </div>
        )}
      </div>
    </div>
  );
}

// ── Card header sub-component ─────────────────────────────────

function CardHeader({
  method,
  window: windowMin,
  onMethodChange,
  onWindowChange,
}: {
  method: MethodToggle;
  window: WindowMinutes;
  onMethodChange: (m: MethodToggle) => void;
  onWindowChange: (w: WindowMinutes) => void;
}) {
  return (
    <div className="flex flex-col gap-2 border-b border-gray-200 px-4 py-2">
      <div className="flex items-center justify-between">
        <p className="text-xs font-medium text-gray-500">Método de acceso:</p>
        <SegmentedControl
          options={[
            { label: "PIN", value: "PIN" as const },
            { label: "RFID", value: "RFID" as const },
          ]}
          selected={method}
          onSelect={onMethodChange}
        />
      </div>
      <div className="flex items-center justify-between">
        <p className="text-xs font-medium text-gray-500">Ventana de análisis:</p>
        <SegmentedControl options={WINDOW_OPTIONS} selected={windowMin} onSelect={onWindowChange} />
      </div>
    </div>
  );
}
