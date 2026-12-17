import apiClient from './apiClient';

export async function fetchBackendHealth() {
  const response = await apiClient.get('/public/health');
  return response.data;
}
