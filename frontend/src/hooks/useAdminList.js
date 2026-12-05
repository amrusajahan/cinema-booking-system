import { useCallback, useEffect, useState } from 'react';

// `fetcher` must be a STABLE function (e.g. an imported API function), or the effect re-runs every render.
export function useAdminList(fetcher) {
    const [items, setItems] = useState(null);     // null = not loaded yet
    const [error, setError] = useState(null);
    const [attempt, setAttempt] = useState(0);

    useEffect(() => {
        const controller = new AbortController();
        fetcher(controller.signal)
            .then((data) => { setItems(data); setError(null); })
            .catch((err) => { if (err.name !== 'AbortError') setError(err); });
        return () => controller.abort();
    }, [fetcher, attempt]);

    const reload = useCallback(() => setAttempt((a) => a + 1), []);
    const loading = items === null && error === null;
    return { items, loading, error, reload };
}