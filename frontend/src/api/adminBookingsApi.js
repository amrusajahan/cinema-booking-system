import { localDayEndExclusiveIso, localDayStartIso } from '../utils/datetime';
import { request } from './httpClient';

// filters: { q, status, from, to, showtimeId, sortBy, dir, page, size }; from/to are "YYYY-MM-DD" local days
export function listBookings(filters, signal) {
    const qs = new URLSearchParams();
    const add = (key, value) => { if (value !== '' && value != null) qs.set(key, String(value)); };

    add('q', filters.q.trim());
    add('status', filters.status);
    add('showtimeId', filters.showtimeId);
    if (filters.from) add('from', localDayStartIso(filters.from));
    if (filters.to) add('to', localDayEndExclusiveIso(filters.to));
    add('sortBy', filters.sortBy);
    add('dir', filters.dir);
    add('page', filters.page);
    add('size', filters.size);

    return request(`/api/admin/bookings?${qs}`, { auth: true, signal });
}

export const cancelBooking = (id) =>
    request(`/api/admin/bookings/${id}/cancel`, { method: 'POST', auth: true });