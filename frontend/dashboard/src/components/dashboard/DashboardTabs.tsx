"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { Settings } from "lucide-react";

import { useDashboard } from "@/context/dashboard-context";
import { AccessEventTable } from "@/components/widgets/AccessEventTable";
import { AccessFrequencyChart } from "@/components/charts/AccessFrequencyChart";
import { AnomalyIndicator } from "@/components/widgets/AnomalyIndicator";
import { PinSecurityCard } from "@/components/widgets/PinSecurityCard";
import { AlarmIndicator } from "@/components/alarms/AlarmIndicator";
import { AlarmHistoryTable } from "@/components/alarms/AlarmHistoryTable";
import { NotificationTable } from "@/components/notifications/NotificationTable";
import { AddRfidCardForm } from "@/components/rfid/AddRfidCardForm";
import { RfidCardTable } from "@/components/rfid/RfidCardTable";
import { getAccessEvents } from "@/services/sensors.service";
import { getAccessFrequency, getPinSecurity } from "@/services/analytics.service";
import type { AccessEventDTO, PaginationInfo } from "@/types/access.types";
import type {
  AccessFrequencyData,
  AccessFrequencyWindow,
  PinLifespanResponse,
} from "@/types/analytics.types";

type TabId = "estado" | "accesos" | "rfid" | "alarmas" | "notificaciones";

interface TabDefinition {
  id: TabId;
  label: string;
}

const TABS: TabDefinition[] = [
  { id: "estado", label: "Estado" },
  { id: "accesos", label: "Accesos" },
  { id: "rfid", label: "RFID" },
  { id: "alarmas", label: "Alarmas" },
  { id: "notificaciones", label: "Notificaciones" },
];

function TabButton({
  active,
  label,
  onClick,
}: {
  active: boolean;
  label: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`cursor-pointer px-4 py-2.5 text-sm font-medium transition-colors
        ${
          active
            ? "border-b-2 border-gray-900 text-gray-900"
            : "border-b-2 border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700"
        }`}
    >
      {label}
    </button>
  );
}

export function DashboardTabs() {
  const { loading, error } = useDashboard();
  const [activeTab, setActiveTab] = useState<TabId>("estado");

  // ── Polling lifecycle refs ──
  const mountedRef = useRef(true);
  const initialLoadRef = useRef(true);

  // ── RFID refresh orchestration ──
  const [refreshKey, setRefreshKey] = useState(0);
  const handleRfidChange = useCallback(() => {
    setRefreshKey((k) => k + 1);
  }, []);

  // ── Access events pagination ──
  const [eventsPage, setEventsPage] = useState(0);
  const [events, setEvents] = useState<AccessEventDTO[]>([]);
  const [eventsPagination, setEventsPagination] = useState<PaginationInfo>({
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  const [eventsLoading, setEventsLoading] = useState(true);
  const [eventsError, setEventsError] = useState<string | null>(null);

  const fetchEvents = useCallback(async (page: number) => {
    if (initialLoadRef.current) setEventsLoading(true);
    setEventsError(null);
    try {
      const result = await getAccessEvents(page);
      if (!mountedRef.current) return;
      setEvents(result.data);
      setEventsPagination(result.pagination);
    } catch (err) {
      if (!mountedRef.current) return;
      setEventsError(err instanceof Error ? err.message : "Error al cargar eventos");
    } finally {
      if (mountedRef.current) setEventsLoading(false);
    }
  }, []);

  const handlePrevious = useCallback(() => {
    setEventsPage((p) => Math.max(0, p - 1));
  }, []);

  const handleNext = useCallback(() => {
    setEventsPage((p) => Math.min(p + 1, Math.max(eventsPagination.totalPages - 1, 0)));
  }, [eventsPagination.totalPages]);

  // ── Pin security state ──
  const [pinSecurity, setPinSecurity] = useState<PinLifespanResponse | null>(null);
  const [pinSecurityLoading, setPinSecurityLoading] = useState(true);
  const [pinSecurityError, setPinSecurityError] = useState<string | null>(null);

  const fetchPinSecurity = useCallback(async () => {
    if (initialLoadRef.current) setPinSecurityLoading(true);
    setPinSecurityError(null);
    try {
      const result = await getPinSecurity();
      if (!mountedRef.current) return;
      setPinSecurity(result);
    } catch (err) {
      if (!mountedRef.current) return;
      setPinSecurityError(err instanceof Error ? err.message : "Error al cargar seguridad del PIN");
    } finally {
      if (mountedRef.current) setPinSecurityLoading(false);
    }
  }, []);

  // ── Access frequency state ──
  const [frequencyData, setFrequencyData] = useState<AccessFrequencyData | null>(null);
  const [frequencyLoading, setFrequencyLoading] = useState(true);
  const [frequencyError, setFrequencyError] = useState<string | null>(null);
  const [accessFrequencyWindow, setAccessFrequencyWindow] = useState<AccessFrequencyWindow>("24H");

  const fetchAccessFrequency = useCallback(async () => {
    try {
      if (initialLoadRef.current) setFrequencyLoading(true);
      setFrequencyError(null);
      const data = await getAccessFrequency(accessFrequencyWindow, 15);
      if (!mountedRef.current) return;
      setFrequencyData(data);
    } catch (err) {
      if (!mountedRef.current) return;
      const message = err instanceof Error ? err.message : "Unknown error";
      setFrequencyError(message);
    } finally {
      if (mountedRef.current) setFrequencyLoading(false);
    }
  }, [accessFrequencyWindow]);

  // ── Polling: initial fetch + 5s interval for all data ──
  useEffect(() => {
    mountedRef.current = true;

    const poll = async () => {
      await Promise.allSettled([
        fetchEvents(eventsPage),
        fetchPinSecurity(),
        fetchAccessFrequency(),
      ]);
      initialLoadRef.current = false;
    };

    // Immediate first fetch
    poll();

    // Then every 5 seconds
    const interval = setInterval(poll, 5000);

    return () => {
      mountedRef.current = false;
      clearInterval(interval);
    };
  }, [eventsPage, fetchEvents, fetchPinSecurity, fetchAccessFrequency]);

  if (loading) {
    return <div className="p-6 text-muted-foreground">Loading dashboard...</div>;
  }

  return (
    <div className="flex flex-col gap-6">
      <header className="flex items-center gap-6 border-b border-gray-200 px-6 py-3">
        <Link href="/dashboard">
          <img
            src="/logo-demanda-nintendo.png"
            alt="Demanda de Nintendo"
            className="h-10 w-auto cursor-pointer"
          />
        </Link>
        <nav className="flex gap-0" role="tablist">
          {TABS.map((tab) => (
            <TabButton
              key={tab.id}
              active={activeTab === tab.id}
              label={tab.label}
              onClick={() => setActiveTab(tab.id)}
            />
          ))}
        </nav>
        <Link
          href="/settings"
          className="ml-auto text-gray-400 transition-colors hover:text-gray-600"
          title="Configuración"
        >
          <Settings className="size-5" />
        </Link>
      </header>

      {error && (
        <div className="rounded-md border border-red-200 bg-red-50 px-4 py-2 text-sm text-red-700">
          API error: {error}
        </div>
      )}

      {/* ── Estado tab ── */}
      {activeTab === "estado" && (
        <div className="flex flex-col gap-6">
          <section>
            <AlarmIndicator />
          </section>
          <section>
            <AccessEventTable
              events={events}
              pagination={eventsPagination}
              loading={eventsLoading}
              error={eventsError}
              page={eventsPage}
              onPrevious={handlePrevious}
              onNext={handleNext}
            />
          </section>
          <section className="grid grid-cols-1 gap-4 md:grid-cols-2">
            <PinSecurityCard
              data={pinSecurity}
              loading={pinSecurityLoading}
              error={pinSecurityError}
            />
            <AnomalyIndicator />
          </section>
          <section>
            <AccessFrequencyChart
              data={frequencyData?.intervals ?? []}
              loading={frequencyLoading}
              error={frequencyError}
              window={accessFrequencyWindow}
              onWindowChange={setAccessFrequencyWindow}
            />
          </section>
        </div>
      )}

      {/* ── Accesos tab ── */}
      {activeTab === "accesos" && (
        <AccessEventTable
          events={events}
          pagination={eventsPagination}
          loading={eventsLoading}
          error={eventsError}
          page={eventsPage}
          onPrevious={handlePrevious}
          onNext={handleNext}
        />
      )}

      {/* ── RFID tab ── */}
      {activeTab === "rfid" && (
        <div className="flex flex-col gap-6">
          <AddRfidCardForm onCardAdded={handleRfidChange} />
          <RfidCardTable key={refreshKey} onCardDeleted={handleRfidChange} />
        </div>
      )}

      {/* ── Alarmas tab ── */}
      {activeTab === "alarmas" && (
        <div className="flex flex-col gap-6">
          <AlarmIndicator />
          <AlarmHistoryTable />
        </div>
      )}

      {/* ── Notificaciones tab ── */}
      {activeTab === "notificaciones" && (
        <div className="flex flex-col gap-6">
          <NotificationTable />
        </div>
      )}
    </div>
  );
}
