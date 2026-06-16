"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { getPinStatus } from "@/services/sensors.service";
import { DashboardSubject, PinStatusSubject } from "@/lib/observer";
import type { PinStatusResponse } from "@/types/access.types";

interface UseSensorPollingReturn {
  pinStatus: PinStatusResponse | null;
  loading: boolean;
  error: string | null;
}

export function useSensorPolling(intervalMs = 5000): UseSensorPollingReturn {
  const [pinStatus, setPinStatus] = useState<PinStatusResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const timeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const mountedRef = useRef(true);

  const fetchData = useCallback(async () => {
    try {
      const status = await getPinStatus();

      if (!mountedRef.current) return;

      setPinStatus(status);
      setError(null);

      PinStatusSubject.getInstance().notifyPinStatus(status);
      DashboardSubject.getInstance().notifyDashboard({
        pinStatus: status,
        accessEvents: [],
      });
    } catch (e) {
      if (!mountedRef.current) return;
      setError(e instanceof Error ? e.message : "Unknown error");
    } finally {
      if (mountedRef.current) {
        setLoading(false);
      }
    }
  }, []);

  const scheduleNext = useCallback(() => {
    timeoutRef.current = setTimeout(async () => {
      await fetchData();
      scheduleNext();
    }, intervalMs);
  }, [fetchData, intervalMs]);

  useEffect(() => {
    mountedRef.current = true;

    fetchData().then(() => {
      if (mountedRef.current) {
        scheduleNext();
      }
    });

    return () => {
      mountedRef.current = false;
      if (timeoutRef.current !== null) {
        clearTimeout(timeoutRef.current);
        timeoutRef.current = null;
      }
    };
  }, [fetchData, scheduleNext]);

  return { pinStatus, loading, error };
}
