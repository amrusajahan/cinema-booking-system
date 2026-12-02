import { request } from './httpClient';

// payload: { showtimeId, customerName, customerEmail, seatIds }
export const createBooking = (payload) =>
    request('/api/bookings', { method: 'POST', body: payload });