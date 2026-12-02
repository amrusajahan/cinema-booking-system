import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, request } from './httpClient';

afterEach(() => vi.unstubAllGlobals());

describe('httpClient.request', () => {
    it('turns a 409 error body into an ApiError carrying code and seatIds', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
            ok: false,
            status: 409,
            json: async () => ({ code: 'SEAT_UNAVAILABLE', message: 'Taken', seatIds: [1, 2] }),
        }));

        const error = await request('/api/bookings', { method: 'POST', body: {} }).catch((e) => e);

        expect(error).toBeInstanceOf(ApiError);
        expect(error.isConflict).toBe(true);
        expect(error.code).toBe('SEAT_UNAVAILABLE');
        expect(error.seatIds).toEqual([1, 2]);
    });

    it('maps validation failures to fieldErrors', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
            ok: false,
            status: 400,
            json: async () => ({ code: 'VALIDATION_FAILED', message: 'Fix fields', fieldErrors: { customerEmail: 'Email is not valid' } }),
        }));

        const error = await request('/api/bookings').catch((e) => e);

        expect(error.fieldErrors.customerEmail).toBe('Email is not valid');
    });

    it('reports an unreachable server as NETWORK_ERROR with status 0', async () => {
        vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));

        const error = await request('/api/showtimes').catch((e) => e);

        expect(error.code).toBe('NETWORK_ERROR');
        expect(error.status).toBe(0);
    });

    it('survives a non-JSON error body', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
            ok: false,
            status: 502,
            json: async () => { throw new Error('not json'); },
        }));

        const error = await request('/api/showtimes').catch((e) => e);

        expect(error.code).toBe('UNKNOWN_ERROR');
    });
});