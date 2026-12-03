const KEY = 'cinema.admin.token';

// Wrapped in try/catch: storage can be unavailable (private mode, blocked cookies).
export const getToken = () => {
    try { return sessionStorage.getItem(KEY); } catch { return null; }
};
export const setToken = (token) => {
    try { sessionStorage.setItem(KEY, token); } catch { /* session just won't survive a reload */ }
};
export const clearToken = () => {
    try { sessionStorage.removeItem(KEY); } catch { /* nothing to clear */ }
};