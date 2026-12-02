import { request } from './httpClient';

export const listShowtimes = (signal) => request('/api/showtimes', { signal });

export const getSeatMap = (showtimeId, signal) =>
    request(`/api/showtimes/${showtimeId}/seats`, { signal });