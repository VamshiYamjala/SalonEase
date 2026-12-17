import apiClient from './apiClient';

export async function fetchCategories() {
  const response = await apiClient.get('/service-categories');
  return response.data;
}

export async function fetchServices(params = {}) {
  const response = await apiClient.get('/services', { params });
  return response.data;
}

export async function fetchServiceById(id) {
  const response = await apiClient.get(`/services/${id}`);
  return response.data;
}

export async function fetchStaff(params = {}) {
  const response = await apiClient.get('/staff', { params });
  return response.data;
}

export async function fetchStaffById(id) {
  const response = await apiClient.get(`/staff/${id}`);
  return response.data;
}

// Admin Service Catalog APIs
export async function adminFetchCategories() {
  const response = await apiClient.get('/admin/service-categories');
  return response.data;
}

export async function adminCreateCategory(payload) {
  const response = await apiClient.post('/admin/service-categories', payload);
  return response.data;
}

export async function adminUpdateCategory(id, payload) {
  const response = await apiClient.put(`/admin/service-categories/${id}`, payload);
  return response.data;
}

export async function adminFetchServices() {
  const response = await apiClient.get('/admin/services');
  return response.data;
}

export async function adminCreateService(payload) {
  const response = await apiClient.post('/admin/services', payload);
  return response.data;
}

export async function adminUpdateService(id, payload) {
  const response = await apiClient.put(`/admin/services/${id}`, payload);
  return response.data;
}

export async function adminDeactivateService(id) {
  const response = await apiClient.delete(`/admin/services/${id}`);
  return response.data;
}

// Admin Staff APIs
export async function adminFetchStaff() {
  const response = await apiClient.get('/admin/staff');
  return response.data;
}

export async function adminCreateStaff(payload) {
  const response = await apiClient.post('/admin/staff', payload);
  return response.data;
}

export async function adminUpdateStaff(id, payload) {
  const response = await apiClient.put(`/admin/staff/${id}`, payload);
  return response.data;
}

export async function adminFetchStaffSchedule(id) {
  const response = await apiClient.get(`/admin/staff/${id}/schedule`);
  return response.data;
}

export async function adminUpdateStaffSchedule(id, payload) {
  const response = await apiClient.put(`/admin/staff/${id}/schedule`, payload);
  return response.data;
}

export async function adminFetchStaffLeaves(id) {
  const response = await apiClient.get(`/admin/staff/${id}/leaves`);
  return response.data;
}

export async function adminAddStaffLeave(id, payload) {
  const response = await apiClient.post(`/admin/staff/${id}/leaves`, payload);
  return response.data;
}

export async function adminRemoveStaffLeave(id, leaveId) {
  const response = await apiClient.delete(`/admin/staff/${id}/leaves/${leaveId}`);
  return response.data;
}
