import { useCallback, useEffect, useState } from 'react';
import { listShowtimes } from '../api/showtimesApi';

export function useShowtimes() {
    const [showtimes, setShowtimes] = useState(null);   // null = not loaded yet
    const [error, setError] = useState(null);
    const [attempt, setAttempt] = useState(0);          // bump to re-run the effect (retry)

    useEffect(() => {
        const controller = new AbortController();
        listShowtimes(controller.signal)
            .then((data) => {
                setShowtimes(data);
                setError(null);
            })
            .catch((err) => {
                if (err.name !== 'AbortError') setError(err);
            });
        return () => controller.abort();                 // cleanup: cancel if we leave the page
    }, [attempt]);

    const retry = useCallback(() => {
        setError(null);
        setAttempt((a) => a + 1);
    }, []);

    // Derived, not stored: we're loading while we have neither data nor an error.
    const loading = showtimes === null && error === null;
    return { showtimes, loading, error, retry };
}