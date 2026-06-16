import type { AccessEventDTO } from "@/types/access.types";

export type AlarmCause = "BRUTE_FORCE" | "DOOR_FORCED" | "IR_INTRUSION";

export interface AlarmEventData {
  id: number;
  cause: AlarmCause;
  method: string;
  active: boolean;
  triggeredAt: string;
  dismissedAt: string | null;
}

export interface PinStatusData {
  pinStatus: "ACTIVE" | "BLOCKED";
  windowMode: "OPEN" | "CLOSED" | null;
  doorState: "OPEN" | "CLOSED" | null;
  windowExpiresAt: string | null;
}

export interface DashboardUpdateData {
  pinStatus: PinStatusData | null;
  accessEvents: AccessEventDTO[];
}
