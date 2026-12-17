import apiClient from './apiClient';

export async function generateAdvanceQr(bookingId) {
  const response = await apiClient.post('/payments/qr', { bookingId });
  return response.data;
}

export async function getPaymentAttempt(attemptId) {
  const response = await apiClient.get(`/payments/${attemptId}`);
  return response.data;
}

export async function fetchBookingAttempts(bookingId) {
  const response = await apiClient.get(`/payments/booking/${bookingId}/attempts`);
  return response.data;
}

export async function submitUtrPayment(attemptId, { transactionReference, customerPaidAt, evidenceFile }) {
  const formData = new FormData();
  formData.append('transactionReference', transactionReference);
  if (customerPaidAt) {
    formData.append('customerPaidAt', customerPaidAt);
  }
  if (evidenceFile) {
    formData.append('evidence', evidenceFile);
  }
  const response = await apiClient.post(`/payments/${attemptId}/submit`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return response.data;
}

export async function fetchMyPayments() {
  const response = await apiClient.get('/payments/my');
  return response.data;
}

export async function recordBalancePayment(payload) {
  const response = await apiClient.post('/payments/balance', payload);
  return response.data;
}

export async function fetchReceiptByPaymentId(paymentId) {
  const response = await apiClient.get(`/payments/receipt/${paymentId}`);
  return response.data;
}

export async function fetchBookingReceipts(bookingId) {
  const response = await apiClient.get(`/payments/booking/${bookingId}/receipts`);
  return response.data;
}
