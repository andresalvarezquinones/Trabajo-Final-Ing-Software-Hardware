export type NotificationChannel = "CONSOLE" | "EMAIL" | "SMS";

export type NotificationStatus = "DELIVERED" | "PENDING" | "FAILED";

export interface NotificationEvent {
  id: number;
  alarmEventId: number | null;
  channel: NotificationChannel;
  status: NotificationStatus;
  sentAt: string;
  errorMessage: string | null;
}

export interface ApiResponse<T> {
  data: T;
  error: { code: string; message: string; status: number; details: unknown } | null;
  pagination: {
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
  } | null;
}
