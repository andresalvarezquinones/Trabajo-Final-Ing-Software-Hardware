export type NotificationStrategy = "CONSOLE" | "EMAIL" | "SMS";

export interface NotificationConfigDTO {
  id: number;
  strategy: NotificationStrategy;
  updatedAt: string;
}

export interface StrategyResponse {
  data: NotificationConfigDTO;
}

export interface StrategyRequest {
  strategy: NotificationStrategy;
}
