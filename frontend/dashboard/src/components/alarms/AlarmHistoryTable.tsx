"use client";

/**
 * Alarm history table for the dashboard.
 *
 * Shows a paginated table of recent alarm events with:
 * - Cause, triggered at, dismissed at, current status
 * - A "Desactivar" button for active alarms
 *
 * Must have `'use client'` because it uses React state and effects.
 */

import { useCallback, useEffect, useState } from "react";
import { Loader2, ShieldAlert, ShieldCheck, X } from "lucide-react";
import type { AlarmEvent } from "@/types/alarm.types";
import { dismissAlarm, fetchAlarmHistory } from "@/services/alarms.service";
import { Button } from "@/components/ui/button";
import { causeLabel } from "@/lib/access-labels";
import { AlarmSubject } from "@/lib/observer";
import type { Observer, AlarmEventData } from "@/lib/observer";

/** Formats an ISO timestamp to a concise locale string. */
function formatTimestamp(iso: string): string {
  try {
    const d = new Date(iso);
    return d.toLocaleString("es-AR", {
      day: "2-digit",
      month: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
    });
  } catch {
    return iso;
  }
}

type Status = "loading" | "loaded" | "error";

export function AlarmHistoryTable() {
  const [status, setStatus] = useState<Status>("loading");
  const [events, setEvents] = useState<AlarmEvent[]>([]);
  const [error, setError] = useState<string | null>(null);

  const loadHistory = useCallback(async () => {
    setStatus("loading");
    try {
      const { events: data } = await fetchAlarmHistory();
      setEvents(data);
      setStatus("loaded");
    } catch {
      setError("No se pudo cargar el historial de alarmas");
      setStatus("error");
    }
  }, []);

  useEffect(() => {
    let cancelled = false;

    loadHistory().then(() => {
      if (cancelled) return;
    });

    return () => {
      cancelled = true;
    };
  }, [loadHistory]);

  useEffect(() => {
    const observer: Observer<AlarmEventData> = {
      update: () => {
        loadHistory();
      },
    };

    AlarmSubject.getInstance().attach(observer);
    return () => {
      AlarmSubject.getInstance().detach(observer);
    };
  }, [loadHistory]);

  async function handleDismiss(id: number) {
    const updated = await dismissAlarm(id);
    if (updated) {
      setEvents((prev) => prev.map((e) => (e.id === id ? updated : e)));
    }
  }

  /* ---------- Loading state ---------- */
  if (status === "loading") {
    return (
      <div
        role="status"
        className="flex items-center justify-center gap-2 rounded-lg border border-border bg-card p-8"
      >
        <Loader2 className="size-5 animate-spin text-muted-foreground" />
        <span className="text-sm text-muted-foreground">Cargando historial de alarmas...</span>
      </div>
    );
  }

  /* ---------- Error state ---------- */
  if (status === "error") {
    return (
      <div className="rounded-lg border border-border bg-card p-6">
        <div className="flex flex-col items-center gap-3 text-center">
          <ShieldAlert className="size-8 text-yellow-500" />
          <p className="text-sm text-muted-foreground">{error}</p>
          <Button variant="outline" size="sm" onClick={loadHistory}>
            Reintentar
          </Button>
        </div>
      </div>
    );
  }

  /* ---------- Loaded / empty ---------- */
  if (events.length === 0) {
    return (
      <div className="rounded-lg border border-border bg-card p-6">
        <div className="flex flex-col items-center gap-3 text-center">
          <ShieldCheck className="size-8 text-green-500" />
          <p className="text-sm text-muted-foreground">No hay eventos de alarma registrados</p>
        </div>
      </div>
    );
  }

  return (
    <div className="rounded-lg border border-border bg-card">
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-border">
              <th className="px-4 py-3 text-left text-xs font-medium uppercase text-muted-foreground">
                Causa
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium uppercase text-muted-foreground">
                Activada
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium uppercase text-muted-foreground">
                Desactivada
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium uppercase text-muted-foreground">
                Estado
              </th>
              <th className="px-4 py-3 text-right text-xs font-medium uppercase text-muted-foreground">
                Acción
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {events.map((event) => (
              <tr key={event.id} className="transition-colors hover:bg-muted/50">
                <td className="px-4 py-3 font-medium text-foreground">
                  {causeLabel(event.cause, event.method)}
                </td>
                <td className="px-4 py-3 text-muted-foreground">
                  {formatTimestamp(event.triggeredAt)}
                </td>
                <td className="px-4 py-3 text-muted-foreground">
                  {event.dismissedAt ? formatTimestamp(event.dismissedAt) : "—"}
                </td>
                <td className="px-4 py-3">
                  {event.active ? (
                    <span className="inline-flex items-center gap-1 rounded-full bg-red-100 px-2 py-0.5 text-xs font-medium text-red-700 dark:bg-red-900/30 dark:text-red-400">
                      <ShieldAlert className="size-3" />
                      Activa
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-700 dark:bg-green-900/30 dark:text-green-400">
                      <ShieldCheck className="size-3" />
                      Resuelta
                    </span>
                  )}
                </td>
                <td className="px-4 py-3 text-right">
                  {event.active ? (
                    <Button variant="outline" size="xs" onClick={() => handleDismiss(event.id)}>
                      <X className="size-3" />
                      Desactivar
                    </Button>
                  ) : (
                    <span className="text-xs text-muted-foreground">—</span>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
