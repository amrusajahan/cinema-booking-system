import { getToken } from '../auth/tokenStore';

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';

export const assetUrl = (path) => (path ? `${BASE_URL}${path}` : null);

// AuthContext registers a function here that logs the user out.
let unauthorizedHandler = null;
export const setUnauthorizedHandler = (fn) => {
    unauthorizedHandler = fn;
};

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

    get isUnauthorized() {
        return this.status === 401;
    }
}

export async function request(path, { method = 'GET', body, signal, auth = false } = {}) {
    const isForm = body instanceof FormData;
    const headers = {};
    if (body && !isForm) headers['Content-Type'] = 'application/json';
    if (auth) {
        const token = getToken();
        if (token) headers.Authorization = `Bearer ${token}`;
    }

    let response;
    try {
        response = await fetch(`${BASE_URL}${path}`, {
            method,
            signal,
            // A JSON Content-Type is what makes the browser send a CORS preflight (OPTIONS) first.
            headers: Object.keys(headers).length ? headers : undefined,
            body: body ? (isForm ? body : JSON.stringify(body)) : undefined,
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

        // An authenticated call was refused as unauthenticated: the token expired or is invalid.
        if (auth && response.status === 401) {
            unauthorizedHandler?.();
        }

        throw new ApiError({
            status: response.status,
            code: payload?.code ?? 'UNKNOWN_ERROR',
            message: payload?.message ?? 'Something went wrong. Please try again.',
            fieldErrors: payload?.fieldErrors,
            seatIds: payload?.seatIds,
        });
    }

    if (response.status === 204) return null;
    return response.json();
}