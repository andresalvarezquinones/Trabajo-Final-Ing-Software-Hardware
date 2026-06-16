"use client";

/**
 * @file RFID Card Management page — HU-005 / ST-003.
 *
 * Orchestrates the add form and the card table.
 * Uses a refreshKey to trigger table refetch after a card is added or deleted.
 *
 * NOTE (ST-004): This page is now also accessible via the dashboard tab
 *   navigation (DashboardTabs → "RFID" tab). The dashboard version
 *   reuses the same AddRfidCardForm + RfidCardTable components.
 *   This standalone page remains functional for direct access at /rfid.
 */

import { useState, useCallback } from "react";
import Link from "next/link";
import { AddRfidCardForm } from "@/components/rfid/AddRfidCardForm";
import { RfidCardTable } from "@/components/rfid/RfidCardTable";

export default function RfidPage() {
  const [refreshKey, setRefreshKey] = useState(0);

  const handleChange = useCallback(() => {
    setRefreshKey((k) => k + 1);
  }, []);

  return (
    <div className="flex flex-col min-h-screen">
      <header className="flex items-center border-b border-gray-200 px-6 py-3">
        <Link
          href="/dashboard"
          className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-900 transition-colors"
        >
          <img
            src="/logo-demanda-nintendo.png"
            alt="Demanda de Nintendo"
            className="h-8 w-auto cursor-pointer"
          />
          <span>← Dashboard</span>
        </Link>
      </header>
      <div className="mx-auto flex w-full max-w-3xl flex-col gap-6 p-6">
        {/* Page header */}
        <div>
          <h1 className="text-xl font-semibold text-gray-900">Gestión de Tarjetas RFID</h1>
          <p className="mt-1 text-sm text-gray-500">
            Administrá las tarjetas RFID autorizadas para acceder al depósito
          </p>
        </div>

        {/* Add card form */}
        <AddRfidCardForm onCardAdded={handleChange} />

        {/* Card table — key forces remount/refetch on changes */}
        <RfidCardTable key={refreshKey} onCardDeleted={handleChange} />
      </div>
    </div>
  );
}
