import apiClient from './apiClient';

export async function registerCustomer(payload) {
  const response = await apiClient.post('/auth/register', payload);
  return response.data;
}

export async function verifyEmailOtp(payload) {
  const response = await apiClient.post('/auth/verify-email', payload);
  return response.data;
}

export async function resendVerificationOtp(payload) {
  const response = await apiClient.post('/auth/resend-otp', payload);
  return response.data;
}

export async function loginUser(payload) {
  const response = await apiClient.post('/auth/login', payload);
  return response.data;
}

export async function refreshAccessToken() {
  const response = await apiClient.post('/auth/refresh');
  return response.data;
}

export async function logoutUser() {
  const response = await apiClient.post('/auth/logout');
  return response.data;
}

export async function fetchCurrentUser() {
  const response = await apiClient.get('/auth/me');
  return response.data;
}
