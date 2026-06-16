"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { fetchLatestAlarm } from "@/services/alarms.service";
import { AlarmSubject } from "@/lib/observer";
import type { AlarmEvent } from "@/types/alarm.types";

interface UseAlarmPollingReturn {
  alarm: AlarmEvent | null;
  loading: boolean;
  error: string | null;
}

export function useAlarmPolling(intervalMs = 5000): UseAlarmPollingReturn {
  const [alarm, setAlarm] = useState<AlarmEvent | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const timeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const mountedRef = useRef(true);

  const fetchData = useCallback(async () => {
    try {
      const latest = await fetchLatestAlarm();

      if (!mountedRef.current) return;

      setAlarm(latest);
      setError(null);

      if (latest) {
        AlarmSubject.getInstance().notifyAlarm(latest);
      }
    } catch (e) {
      if (!mountedRef.current) return;
      setError(e instanceof Error ? e.message : "Error desconocido");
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

  return { alarm, loading, error };
}
