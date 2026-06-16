"use client";

import { ShieldCheck, ShieldAlert, AlertTriangle, Loader2 } from "lucide-react";
import { useAlarmPolling } from "@/hooks/useAlarmPolling";
import { causeLabel } from "@/lib/access-labels";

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

type Status = "loading" | "safe" | "alarm" | "error";

export function AlarmIndicator() {
  const { alarm, loading, error } = useAlarmPolling(5000);

  const status: Status = loading ? "loading" : error ? "error" : alarm?.active ? "alarm" : "safe";

  if (status === "loading") {
    return (
      <div
        role="status"
        className="flex items-center gap-3 rounded-lg border border-border bg-card p-4"
      >
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-muted">
          <Loader2 className="size-5 animate-spin text-muted-foreground" />
        </div>
        <div className="flex flex-col gap-1">
          <div className="h-4 w-32 rounded bg-muted" />
          <div className="h-3 w-48 rounded bg-muted" />
        </div>
      </div>
    );
  }

  if (status === "safe") {
    return (
      <div className="flex items-center gap-3 rounded-lg border border-border bg-card p-4">
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-green-100">
          <ShieldCheck className="size-5 text-green-600" />
        </div>
        <div className="flex flex-col">
          <span className="text-sm font-medium text-foreground">Sistema seguro</span>
          <span className="text-xs text-muted-foreground">
            Sin alarmas activas
            {alarm?.dismissedAt
              ? ` \u00B7 \u00FAltima desactivaci\u00F3n ${formatTimestamp(alarm.dismissedAt)}`
              : ""}
          </span>
        </div>
      </div>
    );
  }

  if (status === "alarm" && alarm) {
    return (
      <div className="flex items-center gap-3 rounded-lg border border-red-200 bg-red-50 p-4">
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-red-100">
          <ShieldAlert className="size-5 animate-pulse text-red-600" />
        </div>
        <div className="flex flex-col">
          <span className="text-sm font-medium text-red-700">Alarma activa</span>
          <span className="text-xs text-red-600">
            {causeLabel(alarm.cause, alarm.method)}
            {" · "}
            {formatTimestamp(alarm.triggeredAt)}
          </span>
        </div>
      </div>
    );
  }

  return (
    <div className="flex items-center gap-3 rounded-lg border border-border bg-card p-4">
      <div className="flex h-10 w-10 items-center justify-center rounded-full bg-yellow-100">
        <AlertTriangle className="size-5 text-yellow-600" />
      </div>
      <div className="flex flex-col">
        <span className="text-sm font-medium text-foreground">Error de conexión</span>
        <span className="text-xs text-muted-foreground">
          No se pudo consultar el estado de la alarma
        </span>
      </div>
    </div>
  );
}
