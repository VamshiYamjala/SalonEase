import apiClient from './apiClient';

export async function fetchReviews(stylistId) {
  const params = stylistId ? { stylistId } : {};
  const response = await apiClient.get('/reviews', { params });
  return response.data;
}

export async function submitReview(payload) {
  const response = await apiClient.post('/reviews', payload);
  return response.data;
}
