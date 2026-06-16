"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { getStrategy, updateStrategy } from "@/services/notification-strategy.service";
import type { NotificationStrategy } from "@/types/notification-strategy.types";
import { Check, Loader2, Save, AlertCircle } from "lucide-react";

const STRATEGY_OPTIONS: { value: NotificationStrategy; label: string }[] = [
  { value: "CONSOLE", label: "Consola (Terminal)" },
  { value: "EMAIL", label: "Correo electrónico" },
  { value: "SMS", label: "SMS" },
];

type PageStatus = "loading" | "loaded" | "error";

export function NotificationStrategyForm() {
  const [pageStatus, setPageStatus] = useState<PageStatus>("loading");
  const [pageError, setPageError] = useState<string | null>(null);

  const [selected, setSelected] = useState<NotificationStrategy>("CONSOLE");
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [saveSuccess, setSaveSuccess] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    getStrategy()
      .then((res) => {
        if (cancelled) return;
        setSelected(res.data.strategy);
        setPageStatus("loaded");
      })
      .catch((err) => {
        if (cancelled) return;
        setPageError(err instanceof Error ? err.message : "Error al cargar configuración");
        setPageStatus("error");
      });
    return () => {
      cancelled = true;
    };
  }, []);

  async function handleSave() {
    setSaveError(null);
    setSaveSuccess(null);
    setSaving(true);
    try {
      await updateStrategy(selected);
      setSaveSuccess("Estrategia de notificación actualizada correctamente");
    } catch (err) {
      setSaveError(err instanceof Error ? err.message : "Error al guardar");
    } finally {
      setSaving(false);
    }
  }

  if (pageStatus === "loading") {
    return (
      <div className="flex items-center justify-center rounded-lg border border-gray-200 p-12">
        <Loader2 className="size-5 animate-spin text-gray-400" />
      </div>
    );
  }

  if (pageStatus === "error") {
    return (
      <div className="rounded-lg border border-gray-200 p-6">
        <div className="flex flex-col items-center gap-3 text-center">
          <AlertCircle className="size-8 text-yellow-500" />
          <p className="text-sm text-gray-500">{pageError}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="rounded-lg border border-gray-200 p-6">
      <h2 className="text-xl font-bold text-gray-900">Canal de notificación</h2>
      <p className="mb-4 mt-1 text-sm text-gray-500">
        Seleccioná el canal por el cual se envían las notificaciones de alarma.
      </p>

      <select
        value={selected}
        onChange={(e) => {
          setSelected(e.target.value as NotificationStrategy);
          setSaveError(null);
          setSaveSuccess(null);
        }}
        disabled={saving}
        className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm text-gray-900 focus:border-blue-400 focus:outline-none focus:ring-2 focus:ring-blue-100"
      >
        {STRATEGY_OPTIONS.map((opt) => (
          <option key={opt.value} value={opt.value}>
            {opt.label}
          </option>
        ))}
      </select>

      <Button type="button" onClick={handleSave} disabled={saving} className="mt-4">
        {saving ? (
          <>
            <Loader2 className="size-4 animate-spin" />
            Guardando...
          </>
        ) : (
          <>
            <Save className="size-4" />
            Guardar
          </>
        )}
      </Button>

      {saveError && (
        <div className="mt-3 flex items-center gap-2 text-sm text-red-600">
          <AlertCircle className="size-4 shrink-0" />
          {saveError}
        </div>
      )}
      {saveSuccess && (
        <div className="mt-3 flex items-center gap-2 text-sm text-green-600">
          <Check className="size-4 shrink-0" />
          {saveSuccess}
        </div>
      )}
    </div>
  );
}
