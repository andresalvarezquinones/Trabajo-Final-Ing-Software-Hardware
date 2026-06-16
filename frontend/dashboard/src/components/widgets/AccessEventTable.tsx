"use client";

/**
 * @file Presentational table of access events (successes and failures).
 *
 * Receives data via props instead of fetching internally — the fetch and
 * pagination state are managed by the parent (dashboard-content.tsx).
 *
 * Table columns:
 *   - Fecha / Hora (ISO-8601 → local format)
 *   - Tipo (✅ Éxito / ❌ Fallo)
 *   - Método (PIN / RFID)
 *   - Causa (only for failures, "—" for successes)
 */

import type { AccessEventDTO, PaginationInfo } from "@/types/access.types";
import { Loader2 } from "lucide-react";
import { causeLabel } from "@/lib/access-labels";

// ── Props ──────────────────────────────────────────────────────

export interface AccessEventTableProps {
  /** Access events for the current page. */
  events: AccessEventDTO[];
  /** Pagination metadata from the backend. */
  pagination: PaginationInfo;
  /** Whether a fetch is in progress. */
  loading: boolean;
  /** Fetch error message, or null if none. */
  error: string | null;
  /** Current page number (0-based). */
  page: number;
  /** Go to the previous page. */
  onPrevious: () => void;
  /** Go to the next page. */
  onNext: () => void;
}

// ── Helpers ────────────────────────────────────────────────────

/**
 * Formats an ISO-8601 timestamp to a locale-independent string.
 * Pattern: DD/MM/YYYY HH:mm  (e.g. "04/06/2026 10:30")
 */
function formatTimestamp(iso: string): string {
  const date = new Date(iso);
  const day = String(date.getDate()).padStart(2, "0");
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const year = date.getFullYear();
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");
  return `${day}/${month}/${year} ${hours}:${minutes}`;
}

// ── Component ──────────────────────────────────────────────────

export function AccessEventTable({
  events,
  pagination,
  loading,
  error,
  page,
  onPrevious,
  onNext,
}: AccessEventTableProps) {
  // ── Loading state ──
  if (loading) {
    return (
      <div className="flex items-center justify-center rounded-lg border border-gray-200 p-8">
        <Loader2 className="h-5 w-5 animate-spin text-gray-400" />
        <span className="ml-2 text-sm text-gray-500">Cargando eventos...</span>
      </div>
    );
  }

  // ── Error state ──
  if (error) {
    return (
      <div className="rounded-lg border border-red-200 bg-red-50 p-4">
        <p className="text-sm font-medium text-red-800">Error al cargar eventos</p>
        <p className="mt-1 text-xs text-red-600">{error}</p>
      </div>
    );
  }

  // ── Empty state ──
  if (pagination.totalElements === 0) {
    return (
      <div className="rounded-lg border border-gray-200 bg-gray-50 p-8 text-center">
        <p className="text-sm text-gray-500">No hay eventos de acceso registrados</p>
      </div>
    );
  }

  // ── Data state ──
  return (
    <div className="rounded-lg border border-gray-200">
      {/* Header */}
      <div className="border-b border-gray-200 px-4 py-3">
        <h3 className="text-sm font-semibold text-gray-900">Historial de Accesos</h3>
      </div>

      {/* Table */}
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-gray-100 bg-gray-50">
              <th className="px-4 py-2.5 font-medium text-gray-600">Fecha / Hora</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Tipo</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Método</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Causa</th>
            </tr>
          </thead>
          <tbody>
            {events.map((event) => (
              <tr
                key={event.eventId}
                className="border-b border-gray-100 last:border-b-0 hover:bg-gray-50"
              >
                <td className="px-4 py-2.5 text-gray-700">{formatTimestamp(event.timestamp)}</td>
                <td className="px-4 py-2.5">
                  {event.success ? (
                    <span className="inline-flex items-center gap-1.5 text-green-700">
                      <span className="flex h-4 w-4 items-center justify-center rounded-full bg-green-100 text-xs">
                        ✓
                      </span>
                      <span>Éxito</span>
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1.5 text-red-700">
                      <span className="flex h-4 w-4 items-center justify-center rounded-full bg-red-100 text-xs">
                        ✕
                      </span>
                      <span>Fallo</span>
                    </span>
                  )}
                </td>
                <td className="px-4 py-2.5 text-gray-700">{event.method}</td>
                <td className="px-4 py-2.5 text-gray-700">
                  {causeLabel(event.cause, event.method)}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Pagination */}
      <div className="flex items-center justify-between border-t border-gray-200 px-4 py-3">
        <p className="text-xs text-gray-500">
          Página {pagination.page + 1} de {pagination.totalPages} &middot;{" "}
          {pagination.totalElements} eventos
        </p>
        <div className="flex gap-2">
          <button
            type="button"
            onClick={onPrevious}
            disabled={page === 0}
            className="cursor-pointer rounded-md border border-gray-200 px-3 py-1 text-xs text-gray-600 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-40"
          >
            ← Anterior
          </button>
          <button
            type="button"
            onClick={onNext}
            disabled={page >= pagination.totalPages - 1}
            className="cursor-pointer rounded-md border border-gray-200 px-3 py-1 text-xs text-gray-600 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-40"
          >
            Siguiente →
          </button>
        </div>
      </div>
    </div>
  );
}
