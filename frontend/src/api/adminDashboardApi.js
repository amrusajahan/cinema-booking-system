import { request } from './httpClient';

// Signature (params, signal) matches what usePagedList calls.
export const getDashboard = ({ days, zone }, signal) =>
    request(`/api/admin/dashboard?${new URLSearchParams({ days: String(days), zone })}`, { auth: true, signal });