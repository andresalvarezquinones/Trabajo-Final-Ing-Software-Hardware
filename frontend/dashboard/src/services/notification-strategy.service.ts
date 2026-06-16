import type {
  NotificationStrategy,
  StrategyRequest,
  StrategyResponse,
} from "@/types/notification-strategy.types";

const API_BASE = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export async function getStrategy(): Promise<StrategyResponse> {
  const res = await fetch(`${API_BASE}/api/admin/notification-strategy`, {
    signal: AbortSignal.timeout(5000),
  });
  if (!res.ok) throw new Error(`Error al obtener estrategia: HTTP ${res.status}`);
  return res.json();
}

export async function updateStrategy(strategy: NotificationStrategy): Promise<StrategyResponse> {
  const res = await fetch(`${API_BASE}/api/admin/notification-strategy`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ strategy } satisfies StrategyRequest),
    signal: AbortSignal.timeout(5000),
  });
  if (!res.ok) throw new Error(`Error al actualizar estrategia: HTTP ${res.status}`);
  return res.json();
}
