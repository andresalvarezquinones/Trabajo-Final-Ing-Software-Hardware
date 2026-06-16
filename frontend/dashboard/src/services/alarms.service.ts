import type { AlarmEvent, ApiResponse } from "@/types/alarm.types";

const BASE_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:5000";

export async function fetchLatestAlarm(): Promise<AlarmEvent | null> {
  const res = await fetch(`${BASE_URL}/api/alarms?page=0&size=1`, {
    method: "GET",
    headers: { "Content-Type": "application/json" },
    signal: AbortSignal.timeout(5000),
  });

  if (!res.ok) {
    return null;
  }

  const body: ApiResponse<AlarmEvent[]> = await res.json();
  const events = body.data;

  if (!Array.isArray(events) || events.length === 0) {
    return null;
  }

  return events[0];
}

export async function fetchAlarmHistory(
  page: number = 0,
  size: number = 10
): Promise<{ events: AlarmEvent[]; total: number }> {
  const res = await fetch(`${BASE_URL}/api/alarms?page=${page}&size=${size}`, {
    method: "GET",
    headers: { "Content-Type": "application/json" },
    signal: AbortSignal.timeout(5000),
  });

  if (!res.ok) {
    return { events: [], total: 0 };
  }

  const body: ApiResponse<AlarmEvent[]> = await res.json();

  if (!Array.isArray(body.data)) {
    return { events: [], total: 0 };
  }

  return {
    events: body.data,
    total: body.pagination?.totalElements ?? body.data.length,
  };
}

export async function dismissAlarm(id: number): Promise<AlarmEvent | null> {
  const res = await fetch(`${BASE_URL}/api/alarms/${id}/dismiss`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    signal: AbortSignal.timeout(5000),
  });

  if (!res.ok) {
    return null;
  }

  const body: ApiResponse<AlarmEvent> = await res.json();
  return body.data ?? null;
}
