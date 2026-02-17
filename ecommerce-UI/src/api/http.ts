import axios from 'axios';
import type { AxiosError } from 'axios';
import { useAppStore } from '../store/useAppStore';

export function trxId() {
  return `trx-${Date.now()}-${Math.floor(Math.random() * 100000)}`;
}

function resolveUrl(rawUrl: string): string {
  const url = String(rawUrl || '').trim();
  // In local Vite dev, proxy gateway traffic to avoid browser CORS noise.
  if (import.meta.env.DEV) {
    const match = url.match(/^https?:\/\/(localhost|127\.0\.0\.1):8080(\/.*)$/i);
    if (match?.[2]) {
      return `/__gw${match[2]}`;
    }
  }
  return url;
}

export async function apiCall<T>(
  method: 'GET' | 'POST' | 'PUT' | 'DELETE',
  url: string,
  data?: unknown,
  auth = true,
): Promise<T> {
  const token = useAppStore.getState().token;
  const resolvedUrl = resolveUrl(url);

  try {
    const response = await axios.request<T>({
      method,
      url: resolvedUrl,
      data,
      headers: {
        'Content-Type': 'application/json',
        'X-Trx-Id': trxId(),
        ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
      },
    });
    return response.data;
  } catch (err) {
    const error = err as AxiosError<unknown>;
    if (error.response?.data) {
      return error.response.data as T;
    }

    return {
      status: 0,
      error: 'Request Failed',
      message: error.message,
      path: resolvedUrl,
    } as T;
  }
}
