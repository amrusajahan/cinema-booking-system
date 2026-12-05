import { request } from './httpClient';

export const listMovies = (signal) => request('/api/admin/movies', { auth: true, signal });
export const createMovie = (data) => request('/api/admin/movies', { method: 'POST', body: data, auth: true });
export const updateMovie = (id, data) => request(`/api/admin/movies/${id}`, { method: 'PUT', body: data, auth: true });
export const deleteMovie = (id) => request(`/api/admin/movies/${id}`, { method: 'DELETE', auth: true });