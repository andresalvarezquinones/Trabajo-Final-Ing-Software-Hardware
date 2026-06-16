import type {
  RfidCardApiResponse,
  RfidCardCreateResponse,
  RfidCardDeleteResponse,
  CreateRfidCardRequest,
} from "@/types/rfid.types";

function getApiBase(): string {
  return process.env.NEXT_PUBLIC_API_URL ?? "";
}

export async function getRfidCards(page = 0, size = 10): Promise<RfidCardApiResponse> {
  const apiBase = getApiBase();
  if (!apiBase) throw new Error("NEXT_PUBLIC_API_URL is not configured");

  const params = new URLSearchParams({ page: String(page), size: String(size) });
  const res = await fetch(`${apiBase}/api/rfid/cards?${params}`);
  if (!res.ok) throw new Error(`Failed to fetch RFID cards: ${res.status}`);
  return res.json();
}

export async function addRfidCard(data: CreateRfidCardRequest): Promise<RfidCardCreateResponse> {
  const apiBase = getApiBase();
  if (!apiBase) throw new Error("NEXT_PUBLIC_API_URL is not configured");

  const res = await fetch(`${apiBase}/api/rfid/cards`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) throw new Error(`Failed to create RFID card: ${res.status}`);
  return res.json();
}

export async function deleteRfidCard(uid: string): Promise<RfidCardDeleteResponse> {
  const apiBase = getApiBase();
  if (!apiBase) throw new Error("NEXT_PUBLIC_API_URL is not configured");

  const res = await fetch(`${apiBase}/api/rfid/cards/${encodeURIComponent(uid)}`, {
    method: "DELETE",
  });
  if (!res.ok) throw new Error(`Failed to delete RFID card: ${res.status}`);
  return res.json();
}
