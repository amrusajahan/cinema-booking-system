import { request } from './httpClient';

export const listHalls = (signal) => request('/api/admin/halls', { auth: true, signal });
export const createHall = (data) => request('/api/admin/halls', { method: 'POST', body: data, auth: true });
export const updateHall = (id, data) => request(`/api/admin/halls/${id}`, { method: 'PUT', body: data, auth: true });
export const deleteHall = (id) => request(`/api/admin/halls/${id}`, { method: 'DELETE', auth: true });