import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import type { ApiErrorResponse, AuthResponse } from '../types/auth';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

// Access token lives strictly in memory — never in localStorage or sessionStorage.
let inMemoryAccessToken: string | null = null;
let unauthorizedHandler: (() => void) | null = null;
let refreshPromise: Promise<AuthResponse | null> | null = null;

export function setAccessToken(token: string | null): void {
  inMemoryAccessToken = token;
}

export function getAccessToken(): string | null {
  return inMemoryAccessToken;
}

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

export function readCookie(name: string): string | null {
  const prefix = `${name}=`;
  const parts = document.cookie.split(';');
  for (const part of parts) {
    const trimmed = part.trim();
    if (trimmed.startsWith(prefix)) {
      return decodeURIComponent(trimmed.substring(prefix.length));
    }
  }
  return null;
}

export const httpClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

// Separate bare client for refresh to avoid interceptor recursion.
const refreshClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

export async function performSingleFlightRefresh(): Promise<AuthResponse | null> {
  if (!refreshPromise) {
    const csrf = readCookie('ls_csrf');
    if (!csrf) {
      setAccessToken(null);
      return null;
    }
    refreshPromise = refreshClient
      .post<AuthResponse>('/auth/refresh', undefined, {
        headers: { 'X-CSRF-Token': csrf },
      })
      .then((res) => {
        setAccessToken(res.data.accessToken);
        return res.data;
      })
      .catch(() => {
        setAccessToken(null);
        return null;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

httpClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const url = config.url || '';
  if (inMemoryAccessToken && !url.startsWith('/auth/login') && !url.startsWith('/auth/register')) {
    config.headers.Authorization = `Bearer ${inMemoryAccessToken}`;
  }
  if (url === '/auth/refresh' || url === '/auth/logout') {
    const csrf = readCookie('ls_csrf');
    if (csrf) {
      config.headers['X-CSRF-Token'] = csrf;
    }
  }
  return config;
});

type RetryableConfig = InternalAxiosRequestConfig & { _retry?: boolean };

const AUTH_NO_RETRY_PATHS = new Set([
  '/auth/login',
  '/auth/register',
  '/auth/refresh',
  '/auth/logout',
  '/auth/forgot-password',
  '/auth/reset-password',
]);

httpClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiErrorResponse>) => {
    const original = error.config as RetryableConfig | undefined;
    const status = error.response?.status;
    const path = original?.url?.split('?')[0] || '';

    if (status === 401 && original && !original._retry && !AUTH_NO_RETRY_PATHS.has(path)) {
      original._retry = true;
      const refreshed = await performSingleFlightRefresh();
      if (refreshed?.accessToken) {
        original.headers.Authorization = `Bearer ${refreshed.accessToken}`;
        return httpClient(original);
      }
      if (unauthorizedHandler) {
        unauthorizedHandler();
      }
    }
    return Promise.reject(error);
  },
);

export interface ParsedApiError {
  message: string;
  fieldErrors: Record<string, string>;
  code?: string;
  status?: number;
  correlationId?: string;
  hint?: string;
}

export function extractApiError(err: unknown): ParsedApiError {
  if (axios.isAxiosError<ApiErrorResponse>(err)) {
    const data = err.response?.data;
    const status = err.response?.status ?? data?.status;
    const code = data?.code;
    const correlationId =
      data?.correlationId ||
      (typeof err.response?.headers?.['x-correlation-id'] === 'string'
        ? err.response.headers['x-correlation-id']
        : undefined);
    const fieldErrors: Record<string, string> = {};
    if (Array.isArray(data?.fieldErrors)) {
      for (const fe of data.fieldErrors) {
        fieldErrors[fe.field] = fe.message;
      }
    }

    let message = data?.message || err.message || 'Request failed. Please try again.';
    let hint: string | undefined;

    if (status === 503 || code === 'SERVICE_UNAVAILABLE') {
      hint =
        'The backend service is not registered as UP in Eureka. Check .\\health-check.ps1, confirm MySQL databases/users are provisioned, and run .\\start-local.ps1.';
    } else if (status === 504 || code === 'GATEWAY_TIMEOUT') {
      hint =
        'The downstream microservice did not respond in time. Inspect service logs under learnsphere-lms\\.local\\logs.';
    } else if (!err.response && err.code === 'ERR_NETWORK') {
      message = 'Unable to reach the API Gateway.';
      hint =
        'Verify that the API Gateway is running on port 8080 and the frontend proxy can reach it.';
    }

    return {
      message,
      fieldErrors,
      code,
      status,
      correlationId,
      hint,
    };
  }
  return {
    message: err instanceof Error ? err.message : 'An unexpected error occurred.',
    fieldErrors: {},
  };
}
