import { request } from './httpClient';

export const login = (username, password) =>
    request('/api/auth/login', { method: 'POST', body: { username, password } });   // public: no token

export const fetchMe = (signal) => request('/api/auth/me', { auth: true, signal });