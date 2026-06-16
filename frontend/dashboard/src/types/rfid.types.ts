export interface RfidCard {
  uid: string;
  description: string;
  active: boolean;
  createdAt: string;
}

export interface CreateRfidCardRequest {
  uid: string;
  description: string;
  active: boolean;
}

export interface RfidCardPagination {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface RfidCardApiResponse {
  data: RfidCard[];
  error: null;
  pagination: RfidCardPagination;
}

export interface RfidCardCreateResponse {
  data: RfidCard;
  error: null;
  pagination: null;
}

export interface RfidCardDeleteResponse {
  data: { message: string };
  error: null;
  pagination: null;
}
