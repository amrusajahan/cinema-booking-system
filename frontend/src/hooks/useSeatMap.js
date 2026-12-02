import { useCallback, useEffect, useRef, useState } from 'react';
import { getSeatMap } from '../api/showtimesApi';

export function useSeatMap(showtimeId, pollMs = 5000) {
    const [seatMap, setSeatMap] = useState(null);
    const [error, setError] = useState(null);
    const controllerRef = useRef(null);

    const refresh = useCallback(async () => {
        controllerRef.current?.abort();                  // a newer request supersedes an older one
        const controller = new AbortController();
        controllerRef.current = controller;
        try {
            const data = await getSeatMap(showtimeId, controller.signal);
            setSeatMap(data);
            setError(null);
        } catch (err) {
            if (err.name !== 'AbortError') setError(err);
        }
    }, [showtimeId]);

    useEffect(() => {
        refresh();                                       // initial load

        // Poll, but not while the tab is hidden (saves requests).
        const timer = setInterval(() => {
            if (!document.hidden) refresh();
        }, pollMs);

        // Catch up immediately when the user returns to the tab.
        const onVisible = () => {
            if (!document.hidden) refresh();
        };
        document.addEventListener('visibilitychange', onVisible);

        return () => {
            clearInterval(timer);
            document.removeEventListener('visibilitychange', onVisible);
            controllerRef.current?.abort();
        };
    }, [refresh, pollMs]);

    const loading = seatMap === null && error === null;
    // If a background poll fails but we still have a map, keep showing it (the page can warn).
    return { seatMap, loading, error, refresh };
}