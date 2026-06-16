import type { ChangePinRequest, ChangePinData, ApiResponse } from "@/types/auth.types";

const API_BASE = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export async function changePin(data: ChangePinRequest): Promise<ChangePinData> {
  const res = await fetch(`${API_BASE}/api/pin/change`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });

  const body: ApiResponse<ChangePinData> = await res.json();

  if (!res.ok || body.error) {
    const message = body.error?.message ?? `HTTP ${res.status}`;
    throw new Error(message);
  }

  if (!body.data) {
    throw new Error("Unexpected empty response");
  }

  return body.data;
}
