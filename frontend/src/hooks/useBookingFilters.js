import { useCallback, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';

export const PAGE_SIZE = 20;
const DEFAULTS = { sortBy: 'createdAt', dir: 'desc', page: 0 };
const FILTER_KEYS = ['q', 'status', 'from', 'to', 'showtimeId'];

export function useBookingFilters() {
    const [params, setParams] = useSearchParams();

    const filters = useMemo(() => ({
        q: params.get('q') ?? '',
        status: params.get('status') ?? '',
        from: params.get('from') ?? '',
        to: params.get('to') ?? '',
        showtimeId: params.get('showtimeId') ?? '',
        sortBy: params.get('sortBy') ?? DEFAULTS.sortBy,
        dir: params.get('dir') ?? DEFAULTS.dir,
        page: Math.max(0, Number.parseInt(params.get('page') ?? '0', 10) || 0),
        size: PAGE_SIZE,
    }), [params]);

    // Merge `changes` into the URL. Empty values and defaults are removed to keep the URL tidy.
    // Changing any filter or sort jumps back to page 0, unless the caller sets the page itself.
    const update = useCallback((changes) => {
        setParams((prev) => {
            const next = new URLSearchParams(prev);
            for (const [key, value] of Object.entries(changes)) {
                if (value === '' || value == null || value === DEFAULTS[key]) next.delete(key);
                else next.set(key, String(value));
            }
            if (!('page' in changes)) next.delete('page');
            return next;
        }, { replace: true });   // replace: filter tweaks shouldn't fill the Back button with history
    }, [setParams]);

    const activeCount = FILTER_KEYS.filter((k) => filters[k] !== '').length;
    const clear = useCallback(() => update(Object.fromEntries(FILTER_KEYS.map((k) => [k, '']))), [update]);

    return { filters, update, clear, activeCount };
}