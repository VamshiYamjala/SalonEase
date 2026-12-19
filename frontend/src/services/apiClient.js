import axios from 'axios';

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api';

let accessTokenGetter = () => null;
let refreshHandler = null;
let refreshPromise = null;

export function configureAuthClient({ getAccessToken, onRefreshToken }) {
  accessTokenGetter = getAccessToken;
  refreshHandler = onRefreshToken;
}

const apiClient = axios.create({
  baseURL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

apiClient.interceptors.request.use((config) => {
  const token = accessTokenGetter ? accessTokenGetter() : null;
  if (token && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error?.config;
    const status = error?.response?.status;
    const url = originalRequest?.url || '';
    const isAuthEndpoint =
      url.includes('/auth/login') ||
      url.includes('/auth/refresh') ||
      url.includes('/auth/register') ||
      url.includes('/auth/verify-email');

    if (
      status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !isAuthEndpoint &&
      refreshHandler
    ) {
      originalRequest._retry = true;
      try {
        if (!refreshPromise) {
          refreshPromise = refreshHandler().finally(() => {
            refreshPromise = null;
          });
        }
        const newToken = await refreshPromise;
        if (newToken) {
          originalRequest.headers.Authorization = `Bearer ${newToken}`;
          return apiClient(originalRequest);
        }
      } catch {
        // Fall through to normalized error
      }
    }

    const isTimeout = error?.code === 'ECONNABORTED';
    const message = isTimeout
      ? 'The request took too long to complete. Please wait a moment and try again.'
      : error?.response?.data?.message ||
        error?.message ||
        'An unexpected network error occurred.';
    return Promise.reject({
      status: status ?? 0,
      message,
      data: error?.response?.data?.data ?? null,
      raw: error,
    });
  }
);

export default apiClient;
