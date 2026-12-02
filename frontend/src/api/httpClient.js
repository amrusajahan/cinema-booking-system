const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';

export class ApiError extends Error {
    constructor({ status, code, message, fieldErrors, seatIds }) {
        super(message);
        this.name = 'ApiError';
        this.status = status;           // HTTP status, or 0 if the server was unreachable
        this.code = code;               // e.g. SEAT_UNAVAILABLE, VALIDATION_FAILED
        this.fieldErrors = fieldErrors ?? {};
        this.seatIds = seatIds ?? [];
    }

    get isConflict() {
        return this.status === 409;
    }
}

export async function request(path, { method = 'GET', body, signal } = {}) {
    let response;
    try {
        response = await fetch(`${BASE_URL}${path}`, {
            method,
            signal,
            // A JSON Content-Type is what makes the browser send a CORS preflight (OPTIONS) first.
            headers: body ? { 'Content-Type': 'application/json' } : undefined,
            body: body ? JSON.stringify(body) : undefined,
        });
    } catch (err) {
        if (err.name === 'AbortError') throw err;   // cancelled on purpose: not a real error
        throw new ApiError({
            status: 0,
            code: 'NETWORK_ERROR',
            message: 'Cannot reach the server. Check your connection and try again.',
        });
    }

    if (!response.ok) {
        let payload = null;
        try {
            payload = await response.json();
        } catch {
            /* the body wasn't JSON; fall through to the generic message */
        }
        throw new ApiError({
            status: response.status,
            code: payload?.code ?? 'UNKNOWN_ERROR',
            message: payload?.message ?? 'Something went wrong. Please try again.',
            fieldErrors: payload?.fieldErrors,
            seatIds: payload?.seatIds,
        });
    }

    return response.json();
}