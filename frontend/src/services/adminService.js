import apiClient from './apiClient';

export async function fetchPendingPayments() {
  const response = await apiClient.get('/admin/payments/pending');
  return response.data;
}

export async function fetchPaymentHistory() {
  const response = await apiClient.get('/admin/payments/history');
  return response.data;
}

export async function fetchPaymentDetail(id) {
  const response = await apiClient.get(`/admin/payments/${id}`);
  return response.data;
}

export async function fetchPaymentEvidenceBlob(id) {
  const response = await apiClient.get(`/admin/payments/${id}/evidence`, {
    responseType: 'blob',
  });
  return response.data;
}

export async function approvePayment(id, payload) {
  const response = await apiClient.post(`/admin/payments/${id}/approve`, payload);
  return response.data;
}

export async function rejectPayment(id, payload) {
  const response = await apiClient.post(`/admin/payments/${id}/reject`, payload);
  return response.data;
}

export async function fetchPaymentSettings() {
  const response = await apiClient.get('/admin/payment-settings');
  return response.data;
}

export async function updatePaymentSettings(payload) {
  const response = await apiClient.put('/admin/payment-settings', payload);
  return response.data;
}

export async function fetchGeneralSettings() {
  const response = await apiClient.get('/admin/settings');
  return response.data;
}

export async function updateGeneralSettings(payload) {
  const response = await apiClient.put('/admin/settings', payload);
  return response.data;
}

export async function fetchAdminBookings() {
  const response = await apiClient.get('/admin/bookings');
  return response.data;
}

export async function updateAdminBookingStatus(id, payload) {
  const response = await apiClient.put(`/admin/bookings/${id}/status`, payload);
  return response.data;
}

export async function fetchCancellations() {
  const response = await apiClient.get('/admin/cancellations');
  return response.data;
}

export async function processRefund(cancellationId, payload) {
  const response = await apiClient.post(`/admin/cancellations/${cancellationId}/refund`, payload);
  return response.data;
}

export async function fetchAdminAreas() {
  const response = await apiClient.get('/admin/home-service/areas');
  return response.data;
}

export async function createAdminArea(payload) {
  const response = await apiClient.post('/admin/home-service/areas', payload);
  return response.data;
}

export async function updateAdminArea(id, payload) {
  const response = await apiClient.put(`/admin/home-service/areas/${id}`, payload);
  return response.data;
}

export async function fetchAdminCustomers() {
  const response = await apiClient.get('/admin/customers');
  return response.data;
}

export async function fetchAdminNotifications() {
  const response = await apiClient.get('/admin/notifications');
  return response.data;
}

export async function fetchRevenueReport() {
  const response = await apiClient.get('/admin/reports/revenue');
  return response.data;
}

export async function fetchBookingsReport() {
  const response = await apiClient.get('/admin/reports/bookings');
  return response.data;
}

export async function fetchServicesReport() {
  const response = await apiClient.get('/admin/reports/services');
  return response.data;
}

export async function fetchStaffReport() {
  const response = await apiClient.get('/admin/reports/staff');
  return response.data;
}
