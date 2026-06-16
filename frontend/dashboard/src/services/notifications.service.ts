import type { NotificationEvent, ApiResponse } from "@/types/notifications.types";

const BASE_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:5000";

export async function fetchNotifications(
  page: number = 0,
  size: number = 10,
  channel?: string
): Promise<{ events: NotificationEvent[]; total: number }> {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (channel) params.set("channel", channel);

  const res = await fetch(`${BASE_URL}/api/notifications?${params}`, {
    method: "GET",
    headers: { "Content-Type": "application/json" },
    signal: AbortSignal.timeout(5000),
  });

  if (!res.ok) {
    return { events: [], total: 0 };
  }

  const body: ApiResponse<NotificationEvent[]> = await res.json();

  if (!Array.isArray(body.data)) {
    return { events: [], total: 0 };
  }

  return {
    events: body.data,
    total: body.pagination?.totalElements ?? body.data.length,
  };
}

export async function fetchLatestNotification(): Promise<NotificationEvent | null> {
  const res = await fetch(`${BASE_URL}/api/notifications/latest`, {
    method: "GET",
    headers: { "Content-Type": "application/json" },
    signal: AbortSignal.timeout(5000),
  });

  if (!res.ok) {
    return null;
  }

  const body: ApiResponse<NotificationEvent> = await res.json();
  return body.data ?? null;
}
