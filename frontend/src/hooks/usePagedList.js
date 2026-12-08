import { useCallback, useEffect, useState } from 'react';

// `fetchPage(params, signal)` must be a stable function; `params` can be a fresh object every render.
export function usePagedList(fetchPage, params) {
    const key = JSON.stringify(params);   // compare by VALUE, so a new-but-equal object doesn't refetch
    const [state, setState] = useState({ data: null, error: null, fetching: true });
    const [attempt, setAttempt] = useState(0);

    useEffect(() => {
        const controller = new AbortController();
        setState((s) => ({ ...s, fetching: true }));
        fetchPage(JSON.parse(key), controller.signal)
            .then((data) => setState({ data, error: null, fetching: false }))
            .catch((err) => {
                if (err.name !== 'AbortError') setState((s) => ({ ...s, error: err, fetching: false }));
            });
        return () => controller.abort();      // typing fast cancels the stale request
    }, [fetchPage, key, attempt]);

    const reload = useCallback(() => setAttempt((a) => a + 1), []);
    const loading = state.data === null && state.error === null;
    return { ...state, loading, reload };
}