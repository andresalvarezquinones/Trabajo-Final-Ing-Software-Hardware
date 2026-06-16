"use client";

import { useEffect, useState, useCallback } from "react";
import { getRfidCards, deleteRfidCard } from "@/services/rfid.service";
import { Button } from "@/components/ui/button";
import { Loader2, Trash2 } from "lucide-react";
import type { RfidCard, RfidCardPagination } from "@/types/rfid.types";

function formatDate(iso: string): string {
  const date = new Date(iso);
  const day = String(date.getDate()).padStart(2, "0");
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const year = date.getFullYear();
  return `${day}/${month}/${year}`;
}

export function RfidCardTable({ onCardDeleted }: { onCardDeleted?: () => void }) {
  const [cards, setCards] = useState<RfidCard[]>([]);
  const [pagination, setPagination] = useState<RfidCardPagination | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [deletingUid, setDeletingUid] = useState<string | null>(null);
  const [confirmUid, setConfirmUid] = useState<string | null>(null);

  const fetchCards = useCallback(async (currentPage: number) => {
    setLoading(true);
    setError(null);

    try {
      const response = await getRfidCards(currentPage);
      setCards(response.data);
      setPagination(response.pagination);
    } catch (err) {
      const message = err instanceof Error ? err.message : "Error desconocido al cargar tarjetas";
      setError(message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchCards(page);
  }, [page, fetchCards]);

  const handlePrevious = () => {
    setPage((p) => Math.max(0, p - 1));
  };

  const handleNext = () => {
    if (pagination && page < pagination.totalPages - 1) {
      setPage((p) => p + 1);
    }
  };

  const handleDeleteRequest = (uid: string) => {
    setConfirmUid(uid);
  };

  const handleDeleteConfirm = async () => {
    if (!confirmUid) return;

    setDeletingUid(confirmUid);
    setError(null);

    try {
      await deleteRfidCard(confirmUid);
      setConfirmUid(null);
      setDeletingUid(null);
      fetchCards(page);
      onCardDeleted?.();
    } catch (err) {
      const message = err instanceof Error ? err.message : "Error desconocido al eliminar tarjeta";
      setError(message);
      setDeletingUid(null);
    }
  };

  const handleDeleteCancel = () => {
    setConfirmUid(null);
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center rounded-lg border border-gray-200 p-8">
        <Loader2 className="h-5 w-5 animate-spin text-gray-400" />
        <span className="ml-2 text-sm text-gray-500">Cargando tarjetas...</span>
      </div>
    );
  }

  if (error && cards.length === 0) {
    return (
      <div className="rounded-lg border border-red-200 bg-red-50 p-4">
        <p className="text-sm font-medium text-red-800">Error al cargar tarjetas</p>
        <p className="mt-1 text-xs text-red-600">{error}</p>
        <Button variant="outline" size="sm" className="mt-3" onClick={() => fetchCards(page)}>
          Reintentar
        </Button>
      </div>
    );
  }

  if (!pagination || pagination.totalElements === 0) {
    return (
      <div className="rounded-lg border border-gray-200 bg-gray-50 p-8 text-center">
        <p className="text-sm text-gray-500">No hay tarjetas RFID registradas</p>
        <p className="mt-1 text-xs text-gray-400">
          Agregá una tarjeta usando el formulario de arriba
        </p>
      </div>
    );
  }

  return (
    <div className="rounded-lg border border-gray-200">
      <div className="border-b border-gray-200 px-4 py-3">
        <h3 className="text-sm font-semibold text-gray-900">Tarjetas RFID registradas</h3>
      </div>

      {confirmUid && (
        <div className="flex items-center justify-between border-b border-yellow-200 bg-yellow-50 px-4 py-3">
          <p className="text-sm text-yellow-800">
            ¿Eliminar tarjeta <span className="font-mono font-medium">{confirmUid}</span>? Esta
            acción no se puede deshacer.
          </p>
          <div className="flex gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={handleDeleteCancel}
              disabled={deletingUid === confirmUid}
            >
              Cancelar
            </Button>
            <Button
              variant="destructive"
              size="sm"
              onClick={handleDeleteConfirm}
              disabled={deletingUid === confirmUid}
            >
              {deletingUid === confirmUid ? "Eliminando..." : "Eliminar"}
            </Button>
          </div>
        </div>
      )}

      {error && (
        <div className="border-b border-red-200 bg-red-50 px-4 py-2">
          <p className="text-xs text-red-600">{error}</p>
        </div>
      )}

      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-gray-100 bg-gray-50">
              <th className="px-4 py-2.5 font-medium text-gray-600">UID</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Descripción</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Estado</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Fecha de alta</th>
              <th className="px-4 py-2.5 font-medium text-gray-600">Acciones</th>
            </tr>
          </thead>
          <tbody>
            {cards.map((card) => (
              <tr
                key={card.uid}
                className="border-b border-gray-100 last:border-b-0 hover:bg-gray-50"
              >
                <td className="px-4 py-2.5 font-mono text-xs text-gray-700">{card.uid}</td>
                <td className="px-4 py-2.5 text-gray-700">{card.description}</td>
                <td className="px-4 py-2.5">
                  <span
                    className={`inline-block rounded-full px-2 py-0.5 text-xs font-medium ${
                      card.active ? "bg-green-100 text-green-700" : "bg-red-100 text-red-700"
                    }`}
                  >
                    {card.active ? "Activa" : "Inactiva"}
                  </span>
                </td>
                <td className="px-4 py-2.5 text-gray-700">{formatDate(card.createdAt)}</td>
                <td className="px-4 py-2.5">
                  <Button
                    variant="ghost"
                    size="xs"
                    onClick={() => handleDeleteRequest(card.uid)}
                    disabled={deletingUid === card.uid}
                    className="text-red-500 hover:text-red-700"
                  >
                    <Trash2 className="h-4 w-4" />
                    <span className="sr-only">Eliminar {card.description}</span>
                  </Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="flex items-center justify-between border-t border-gray-200 px-4 py-3">
        <p className="text-xs text-gray-500">
          Página {pagination.page + 1} de {pagination.totalPages} &middot;{" "}
          {pagination.totalElements} tarjetas
        </p>
        <div className="flex gap-2">
          <Button variant="outline" size="sm" onClick={handlePrevious} disabled={page === 0}>
            ← Anterior
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={handleNext}
            disabled={!pagination || page >= pagination.totalPages - 1}
          >
            Siguiente →
          </Button>
        </div>
      </div>
    </div>
  );
}
