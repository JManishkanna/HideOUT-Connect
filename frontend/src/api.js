import axios from 'axios';
import { useAuthStore } from './store/auth.js';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1',
  withCredentials: true,
});

api.interceptors.request.use((config) => {
  const token = useAuthStore.getState().accessToken;
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

let refreshRequest;
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const request = error.config;
    if (error.response?.status !== 401 || !request || request._retried || request.url?.includes('/auth/')) {
      return Promise.reject(error);
    }

    request._retried = true;
    refreshRequest ||= api.post('/auth/refresh')
      .then(({ data }) => {
        useAuthStore.getState().setSession(data);
        return data.accessToken;
      })
      .catch((refreshError) => {
        useAuthStore.getState().clearSession();
        throw refreshError;
      })
      .finally(() => {
        refreshRequest = undefined;
      });

    const token = await refreshRequest;
    request.headers.Authorization = `Bearer ${token}`;
    return api(request);
  },
);

export default api;
