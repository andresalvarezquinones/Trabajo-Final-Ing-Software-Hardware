"use client";

import { useState } from "react";
import { addRfidCard } from "@/services/rfid.service";
import { Button } from "@/components/ui/button";
import { Plus, Loader2 } from "lucide-react";

export function AddRfidCardForm({ onCardAdded }: { onCardAdded?: () => void }) {
  const [uid, setUid] = useState("");
  const [description, setDescription] = useState("");
  const [active, setActive] = useState(true);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  function validate(): string | null {
    if (!uid.trim()) return "El UID de la tarjeta es obligatorio";
    if (!description.trim()) return "La descripción o nombre del dueño es obligatorio";
    return null;
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setSuccess(null);

    const validationError = validate();
    if (validationError) {
      setError(validationError);
      return;
    }

    setLoading(true);

    try {
      const response = await addRfidCard({
        uid: uid.trim(),
        description: description.trim(),
        active,
      });
      setSuccess(`Tarjeta ${response.data.uid} agregada correctamente`);
      setUid("");
      setDescription("");
      setActive(true);
      onCardAdded?.();
    } catch (err) {
      const message = err instanceof Error ? err.message : "Error desconocido al agregar tarjeta";
      setError(message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-lg border border-gray-200 p-4">
      <h2 className="mb-1 text-xl font-bold text-gray-900">Agregar nueva tarjeta</h2>
      <p className="mb-3 text-sm text-gray-500">
        Administrá las tarjetas RFID autorizadas para acceder al depósito.
      </p>

      <div className="flex flex-col gap-3 sm:flex-row sm:items-end">
        <div className="flex-1">
          <label htmlFor="rfid-uid" className="mb-1 block text-xs font-medium text-gray-600">
            UID de la tarjeta
          </label>
          <input
            id="rfid-uid"
            type="text"
            placeholder="AA:BB:CC:DD:EE:FF"
            value={uid}
            onChange={(e) => {
              setUid(e.target.value);
              setError(null);
              setSuccess(null);
            }}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm text-gray-900 placeholder-gray-400 focus:border-blue-400 focus:outline-none focus:ring-2 focus:ring-blue-100"
            disabled={loading}
          />
        </div>

        <div className="flex-1">
          <label
            htmlFor="rfid-description"
            className="mb-1 block text-xs font-medium text-gray-600"
          >
            Descripción / Dueño
          </label>
          <input
            id="rfid-description"
            type="text"
            placeholder="Nombre de la persona"
            value={description}
            onChange={(e) => {
              setDescription(e.target.value);
              setError(null);
              setSuccess(null);
            }}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm text-gray-900 placeholder-gray-400 focus:border-blue-400 focus:outline-none focus:ring-2 focus:ring-blue-100"
            disabled={loading}
          />
        </div>

        <div className="flex items-center gap-2 pb-1">
          <input
            id="rfid-active"
            type="checkbox"
            checked={active}
            onChange={(e) => {
              setActive(e.target.checked);
              setError(null);
              setSuccess(null);
            }}
            disabled={loading}
            className="h-4 w-4 rounded border-gray-300 text-blue-600 focus:ring-blue-500"
          />
          <label htmlFor="rfid-active" className="text-xs font-medium text-gray-600">
            Activa
          </label>
        </div>

        <Button type="submit" disabled={loading} className="shrink-0">
          {loading ? (
            <>
              <Loader2 className="h-4 w-4 animate-spin" />
              Agregando...
            </>
          ) : (
            <>
              <Plus className="h-4 w-4" />
              Agregar
            </>
          )}
        </Button>
      </div>

      {error && <p className="mt-2 text-xs text-red-600">{error}</p>}
      {success && <p className="mt-2 text-xs text-green-600">{success}</p>}
    </form>
  );
}
