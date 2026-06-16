"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import {
  Loader2,
  Bell,
  Mail,
  Smartphone,
  Terminal,
  CheckCircle,
  XCircle,
  Clock,
} from "lucide-react";
import type {
  NotificationEvent,
  NotificationChannel,
  NotificationStatus,
} from "@/types/notifications.types";
import { fetchNotifications } from "@/services/notifications.service";

const CHANNEL_ICONS: Record<NotificationChannel, typeof Bell> = {
  CONSOLE: Terminal,
  EMAIL: Mail,
  SMS: Smartphone,
};

const CHANNEL_LABELS: Record<NotificationChannel, string> = {
  CONSOLE: "Consola",
  EMAIL: "Email",
  SMS: "SMS",
};

const STATUS_ICONS: Record<NotificationStatus, typeof Bell> = {
  DELIVERED: CheckCircle,
  PENDING: Clock,
  FAILED: XCircle,
};

const STATUS_LABELS: Record<NotificationStatus, string> = {
  DELIVERED: "Entregado",
  PENDING: "Pendiente",
  FAILED: "Fallido",
};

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

export function NotificationTable() {
  const [status, setStatus] = useState<Status>("loading");
  const [events, setEvents] = useState<NotificationEvent[]>([]);
  const [error, setError] = useState<string | null>(null);

  const timeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const mountedRef = useRef(true);
  const initialLoadRef = useRef(true);

  const loadNotifications = useCallback(async () => {
    if (initialLoadRef.current) {
      setStatus("loading");
    }
    try {
      const { events: data } = await fetchNotifications();
      if (!mountedRef.current) return;
      setEvents(data);
      setStatus("loaded");
      initialLoadRef.current = false;
    } catch {
      if (!mountedRef.current) return;
      setError("No se pudieron cargar las notificaciones");
      setStatus("error");
    }
  }, []);

  useEffect(() => {
    mountedRef.current = true;

    loadNotifications();

    const poll = () => {
      timeoutRef.current = setTimeout(async () => {
        if (!mountedRef.current) return;
        await loadNotifications();
        poll();
      }, 5000);
    };

    poll();

    return () => {
      mountedRef.current = false;
      if (timeoutRef.current !== null) {
        clearTimeout(timeoutRef.current);
        timeoutRef.current = null;
      }
    };
  }, [loadNotifications]);

  if (status === "loading") {
    return (
      <div
        role="status"
        className="flex items-center justify-center gap-2 rounded-lg border border-border bg-card p-8"
      >
        <Loader2 className="size-5 animate-spin text-muted-foreground" />
        <span className="text-sm text-muted-foreground">Cargando notificaciones...</span>
      </div>
    );
  }

  if (status === "error") {
    return (
      <div className="rounded-lg border border-border bg-card p-6">
        <div className="flex flex-col items-center gap-3 text-center">
          <Bell className="size-8 text-yellow-500" />
          <p className="text-sm text-muted-foreground">{error}</p>
          <button
            type="button"
            onClick={loadNotifications}
            className="cursor-pointer rounded-md border border-border bg-card px-3 py-1.5 text-sm text-foreground hover:bg-muted"
          >
            Reintentar
          </button>
        </div>
      </div>
    );
  }

  if (events.length === 0) {
    return (
      <div className="rounded-lg border border-border bg-card p-6">
        <div className="flex flex-col items-center gap-3 text-center">
          <Bell className="size-8 text-muted-foreground" />
          <p className="text-sm text-muted-foreground">No hay notificaciones registradas</p>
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
                Canal
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium uppercase text-muted-foreground">
                Estado
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium uppercase text-muted-foreground">
                Enviada
              </th>
              <th className="px-4 py-3 text-right text-xs font-medium uppercase text-muted-foreground">
                ID Alarma
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {events.map((event) => {
              const ChannelIcon = CHANNEL_ICONS[event.channel];
              const StatusIcon = STATUS_ICONS[event.status];

              return (
                <tr key={event.id} className="transition-colors hover:bg-muted/50">
                  <td className="px-4 py-3">
                    <span className="inline-flex items-center gap-1.5 text-foreground">
                      <ChannelIcon className="size-4" />
                      {CHANNEL_LABELS[event.channel]}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-medium ${
                        event.status === "DELIVERED"
                          ? "bg-green-100 text-green-700"
                          : event.status === "FAILED"
                            ? "bg-red-100 text-red-700"
                            : "bg-yellow-100 text-yellow-700"
                      }`}
                    >
                      <StatusIcon className="size-3" />
                      {STATUS_LABELS[event.status]}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-muted-foreground">
                    {formatTimestamp(event.sentAt)}
                  </td>
                  <td className="px-4 py-3 text-right text-muted-foreground">
                    {event.alarmEventId ?? "—"}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
