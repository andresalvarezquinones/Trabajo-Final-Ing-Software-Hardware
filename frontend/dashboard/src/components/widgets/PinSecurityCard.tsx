"use client";

/**
 * @file Security health card for the current PIN credential.
 *
 * Displays the PIN's age, security status, recommendations, and a link
 * to the PIN change form. Consumes GET /api/analytics/pin-security.
 *
 * When the PIN is blocked (brute-force), an "Desbloquear" button appears
 * alongside the existing "Cambiar PIN" button.
 *
 * State priority (first match renders):
 * 1. loading → skeleton / spinner
 * 2. error   → red error message
 * 3. empty   → grey "not available" placeholder
 * 4. success → full card with metrics, badge, and buttons
 */

import { useState } from "react";
import { useRouter } from "next/navigation";
import {
  ShieldCheck,
  AlertTriangle,
  AlertCircle,
  Calendar,
  KeyRound,
  ArrowRight,
  Loader2,
  Unlock,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { useAlarmSubscription } from "@/hooks/useAlarmSubscription";
import { PinStatusSubject } from "@/lib/observer";
import { unblockPin } from "@/services/sensors.service";
import type { PinLifespanResponse, PinSecurityStatus } from "@/types/analytics.types";

// ── Props ──────────────────────────────────────────────────────

export interface PinSecurityCardProps {
  /** The PIN security analysis payload, or null when not yet loaded. */
  data: PinLifespanResponse | null;
  /** Whether a fetch is in progress. */
  loading: boolean;
  /** Fetch error message, or null if none. */
  error: string | null;
}

// ── Helpers ────────────────────────────────────────────────────

/**
 * Formats an ISO-8601 date string to a locale-independent short format.
 * Pattern: DD/MM/YYYY  (e.g. "25/06/2026")
 */
function formatDate(iso: string): string {
  const date = new Date(iso);
  const day = String(date.getUTCDate()).padStart(2, "0");
  const month = String(date.getUTCMonth() + 1).padStart(2, "0");
  const year = date.getUTCFullYear();
  return `${day}/${month}/${year}`;
}

/**
 * Returns the Tailwind color classes and icon for a given PIN security status.
 */
function statusStyles(status: PinSecurityStatus): {
  border: string;
  bg: string;
  badgeBg: string;
  badgeText: string;
  iconBg: string;
  Icon: React.ComponentType<{ className?: string }>;
} {
  switch (status) {
    case "Seguro":
      return {
        border: "border-green-200",
        bg: "bg-green-50",
        badgeBg: "bg-green-100",
        badgeText: "text-green-800",
        iconBg: "bg-green-100",
        Icon: ShieldCheck,
      };
    case "Advertencia":
      return {
        border: "border-amber-200",
        bg: "bg-amber-50",
        badgeBg: "bg-amber-100",
        badgeText: "text-amber-800",
        iconBg: "bg-amber-100",
        Icon: AlertTriangle,
      };
    case "Crítico":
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

// ── Component ──────────────────────────────────────────────────

export function PinSecurityCard({ data, loading, error }: PinSecurityCardProps) {
  const router = useRouter();
  const pinStatus = useAlarmSubscription(PinStatusSubject.getInstance());
  const [unblocking, setUnblocking] = useState(false);
  const isBlocked = pinStatus?.pinStatus === "BLOCKED";

  const handleUnblock = async () => {
    setUnblocking(true);
    try {
      await unblockPin();
    } finally {
      setUnblocking(false);
    }
  };

  // ── Loading state ──
  if (loading) {
    return (
      <div className="flex items-center justify-center rounded-lg border border-gray-200 p-8">
        <Loader2 className="h-5 w-5 animate-spin text-gray-400" />
        <span className="ml-2 text-sm text-gray-500">Cargando seguridad del PIN...</span>
      </div>
    );
  }

  // ── Error state ──
  if (error) {
    return (
      <div className="rounded-lg border border-red-200 bg-red-50 p-4">
        <p className="text-sm font-medium text-red-800">Error al cargar seguridad del PIN</p>
        <p className="mt-1 text-xs text-red-600">{error}</p>
      </div>
    );
  }

  // ── Empty state ──
  if (!data) {
    return (
      <div className="rounded-lg border border-gray-200 bg-gray-50 p-8 text-center">
        <KeyRound className="mx-auto h-8 w-8 text-gray-300" />
        <p className="mt-2 text-sm text-gray-500">Seguridad del PIN — no disponible</p>
      </div>
    );
  }

  // ── Success state ──
  const { border, bg, badgeBg, badgeText, iconBg, Icon } = statusStyles(data.status);

  return (
    <div className={cn("rounded-lg border p-5", border, bg)}>
      {/* Header: icon + title + badge */}
      <div className="flex items-start justify-between">
        <div className="flex items-center gap-3">
          <div className={cn("flex h-10 w-10 items-center justify-center rounded-full", iconBg)}>
            <Icon className={cn("h-5 w-5", badgeText)} />
          </div>
          <div>
            <p className="text-sm font-semibold text-gray-900">Seguridad del PIN</p>
            <p className="text-xs text-gray-500">Estado de la credencial</p>
          </div>
        </div>
        <span
          className={cn(
            "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium",
            badgeBg,
            badgeText
          )}
        >
          {data.status}
        </span>
      </div>

      {/* Main metric: days since change */}
      <div className="mt-5 flex items-baseline gap-1.5">
        <span className="text-4xl font-bold tracking-tight text-gray-900">
          {data.daysSinceChange}
        </span>
        <span className="text-sm text-gray-500">días desde el último cambio</span>
      </div>

      {/* Recommendation */}
      <p className="mt-2 text-sm text-gray-600">{data.recommendation}</p>

      {/* Secondary metrics grid */}
      <div className="mt-5 grid grid-cols-3 gap-4 border-t border-gray-200 pt-4">
        <div>
          <p className="text-xs text-gray-500">Vida promedio</p>
          <p className="mt-0.5 text-sm font-medium text-gray-900">
            {data.averageLifespanDays} días
          </p>
        </div>
        <div>
          <p className="text-xs text-gray-500">Cambios totales</p>
          <p className="mt-0.5 text-sm font-medium text-gray-900">{data.totalPinChanges}</p>
        </div>
        <div>
          <p className="text-xs text-gray-500">Accesos desde cambio</p>
          <p className="mt-0.5 text-sm font-medium text-gray-900">{data.accessCountSinceChange}</p>
        </div>
      </div>

      {/* Next change date */}
      <div className="mt-3 flex items-center gap-1.5 text-xs text-gray-500">
        <Calendar className="h-3.5 w-3.5" />
        <span>Próximo cambio recomendado: {formatDate(data.nextChangeDate)}</span>
      </div>

      {/* Action buttons */}
      <div className="mt-4 flex gap-2">
        <button
          type="button"
          onClick={() => router.push("/pin")}
          className={cn(
            "inline-flex cursor-pointer items-center gap-2 rounded-md px-4 py-2 text-sm font-medium transition-colors",
            "bg-gray-900 text-white hover:bg-gray-700"
          )}
        >
          <KeyRound className="h-4 w-4" />
          Cambiar PIN
          <ArrowRight className="h-4 w-4" />
        </button>
        {isBlocked && (
          <button
            type="button"
            onClick={handleUnblock}
            disabled={unblocking}
            className={cn(
              "inline-flex cursor-pointer items-center gap-2 rounded-md px-4 py-2 text-sm font-medium transition-colors",
              "bg-red-600 text-white hover:bg-red-700 disabled:opacity-50"
            )}
          >
            {unblocking ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Unlock className="h-4 w-4" />
            )}
            Desbloquear
          </button>
        )}
      </div>
    </div>
  );
}
