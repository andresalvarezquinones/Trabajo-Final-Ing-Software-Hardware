export interface ChangePinRequest {
  oldPin: number;
  newPin: number;
  confirmPin: number;
}

export interface ChangePinData {
  updatedAt: string;
}

export interface ApiErrorDetail {
  field: string;
  message: string;
}

export interface ApiError {
  code: string;
  message: string;
  details: ApiErrorDetail[] | null;
}

export interface ApiResponse<T> {
  data: T | null;
  error: ApiError | null;
  pagination: null;
}
