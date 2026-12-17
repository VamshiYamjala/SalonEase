import apiClient from './apiClient';

export async function fetchAssignedAppointments() {
  const response = await apiClient.get('/staff-portal/appointments');
  return response.data;
}

export async function updateAssignedAppointmentStatus(id, payload) {
  const response = await apiClient.put(`/staff-portal/appointments/${id}/status`, payload);
  return response.data;
}
