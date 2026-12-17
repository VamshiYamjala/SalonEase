import apiClient from './apiClient';

export async function fetchServiceAreas() {
  const response = await apiClient.get('/home-service/areas');
  return response.data;
}

export async function fetchAvailability(params) {
  const response = await apiClient.get('/availability', {
    params,
    paramsSerializer: { indexes: null },
  });
  return response.data;
}

export async function createBookingHold(payload) {
  const response = await apiClient.post('/bookings/hold', payload);
  return response.data;
}

export async function confirmBookingHold(payload) {
  const response = await apiClient.post('/bookings', payload);
  return response.data;
}

export async function fetchMyBookings() {
  const response = await apiClient.get('/bookings/my');
  return response.data;
}

export async function fetchBookingById(id) {
  const response = await apiClient.get(`/bookings/${id}`);
  return response.data;
}

export async function cancelBooking(id, payload) {
  const response = await apiClient.post(`/bookings/${id}/cancel`, payload);
  return response.data;
}

export async function rescheduleBooking(id, payload) {
  const response = await apiClient.post(`/bookings/${id}/reschedule`, payload);
  return response.data;
}
