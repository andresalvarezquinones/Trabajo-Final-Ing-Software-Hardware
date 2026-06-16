"use client";

import { createContext, useContext, type ReactNode } from "react";
import { useSensorPolling } from "@/hooks/useSensorPolling";
import type { PinStatusResponse } from "@/types/access.types";

interface DashboardContextValue {
  pinStatus: PinStatusResponse | null;
  loading: boolean;
  error: string | null;
}

const DashboardContext = createContext<DashboardContextValue | null>(null);

export function DashboardProvider({
  intervalMs = 5000,
  children,
}: {
  intervalMs?: number;
  children: ReactNode;
}) {
  const { pinStatus, loading, error } = useSensorPolling(intervalMs);

  return (
    <DashboardContext.Provider value={{ pinStatus, loading, error }}>
      {children}
    </DashboardContext.Provider>
  );
}

export function useDashboard(): DashboardContextValue {
  const ctx = useContext(DashboardContext);
  if (!ctx) {
    throw new Error("useDashboard must be used inside <DashboardProvider>");
  }
  return ctx;
}
