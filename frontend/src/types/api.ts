export type ApiResponse<T> = {
  success: boolean;
  message: string;
  data: T;
  errors: string[];
  timestamp: string;
};

export type PageResponse<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
};

export type ApiErrorStatus = 0 | 400 | 401 | 403 | 404 | 409 | number;

export class ApiClientError extends Error {
  readonly status: ApiErrorStatus;
  readonly errors: string[];
  readonly response?: ApiResponse<unknown>;

  constructor(message: string, status: ApiErrorStatus, errors: string[] = [], response?: ApiResponse<unknown>) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.errors = errors;
    this.response = response;
  }
}
