import { request } from './httpClient';

export const listUpcomingShowtimes = (signal) => request('/api/admin/showtimes', { auth: true, signal });
export const listAllShowtimes = (signal) => request('/api/admin/showtimes?includePast=true', { auth: true, signal });
export const createShowtime = (data) => request('/api/admin/showtimes', { method: 'POST', body: data, auth: true });
export const updateShowtime = (id, data) => request(`/api/admin/showtimes/${id}`, { method: 'PUT', body: data, auth: true });
export const deleteShowtime = (id) => request(`/api/admin/showtimes/${id}`, { method: 'DELETE', auth: true });