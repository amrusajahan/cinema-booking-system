import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { fetchMe, login as loginRequest } from '../api/authApi';
import { setUnauthorizedHandler } from '../api/httpClient';
import { clearToken, getToken, setToken } from './tokenStore';

const AuthContext = createContext(null);

// status: 'checking' (validating a stored token) | 'anonymous' | 'authenticated'
export function AuthProvider({ children }) {
    const [state, setState] = useState(() => ({
        status: getToken() ? 'checking' : 'anonymous',
        user: null,
    }));

    const logout = useCallback(() => {
        clearToken();
        setState({ status: 'anonymous', user: null });
    }, []);

    // If any admin API call gets a 401 (expired token), sign out everywhere.
    useEffect(() => {
        setUnauthorizedHandler(logout);
        return () => setUnauthorizedHandler(null);
    }, [logout]);

    // On page load, ask the server whether the stored token is still good.
    useEffect(() => {
        if (!getToken()) return;
        const controller = new AbortController();
        fetchMe(controller.signal)
            .then((me) => setState({ status: 'authenticated', user: me }))
            .catch((err) => {
                if (err.name === 'AbortError') return;
                // A 401 already cleared the token via the handler. For other errors (server down)
                // we just show the login page and keep the token for next time.
                setState({ status: 'anonymous', user: null });
            });
        return () => controller.abort();
    }, []);

    const login = useCallback(async (username, password) => {
        const result = await loginRequest(username, password);   // throws ApiError on failure
        setToken(result.token);
        setState({ status: 'authenticated', user: { username: result.username, roles: result.roles } });
    }, []);

    const value = useMemo(() => ({ ...state, login, logout }), [state, login, logout]);
    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
    const ctx = useContext(AuthContext);
    if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
    return ctx;
}