import { useEffect, useState } from 'react';

const inputClass =
    'rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 text-sm text-slate-100 placeholder-slate-500 outline-none focus:border-amber-400 focus:ring-2 focus:ring-amber-400/30';

export default function BookingFilters({ filters, onChange, onClear, activeCount }) {
    const [text, setText] = useState(filters.q);

    // The URL changed from elsewhere (Clear, Back, a pasted link): adopt it.
    useEffect(() => { setText(filters.q); }, [filters.q]);

    // Typing: wait for a pause, then commit to the URL.
    useEffect(() => {
        if (text === filters.q) return;
        const timer = setTimeout(() => onChange({ q: text }), 400);
        return () => clearTimeout(timer);
    }, [text, filters.q, onChange]);

    return (
        <div className="mb-4 flex flex-wrap items-end gap-3">
            <div className="min-w-56 flex-1">
                <label htmlFor="bk-search" className="mb-1 block text-xs font-medium text-slate-400">Search</label>
                <input id="bk-search" type="search" className={`${inputClass} w-full`} placeholder="Name, email or #booking number"
                       value={text} onChange={(e) => setText(e.target.value)} />
            </div>

            <div>
                <label htmlFor="bk-status" className="mb-1 block text-xs font-medium text-slate-400">Status</label>
                <select id="bk-status" className={inputClass} value={filters.status} onChange={(e) => onChange({ status: e.target.value })}>
                    <option value="">All</option>
                    <option value="CONFIRMED">Confirmed</option>
                    <option value="PENDING">Pending</option>
                    <option value="CANCELLED">Cancelled</option>
                </select>
            </div>

            <div>
                <label htmlFor="bk-from" className="mb-1 block text-xs font-medium text-slate-400">Booked from</label>
                <input id="bk-from" type="date" className={inputClass} value={filters.from} max={filters.to || undefined}
                       onChange={(e) => onChange({ from: e.target.value })} />
            </div>
            <div>
                <label htmlFor="bk-to" className="mb-1 block text-xs font-medium text-slate-400">Booked to</label>
                <input id="bk-to" type="date" className={inputClass} value={filters.to} min={filters.from || undefined}
                       onChange={(e) => onChange({ to: e.target.value })} />
            </div>

            {filters.showtimeId && (
                <button type="button" onClick={() => onChange({ showtimeId: '' })}
                        className="rounded-full bg-amber-400/15 px-3 py-2 text-sm text-amber-300 hover:bg-rose-500/20 hover:text-rose-300">
                    Showtime #{filters.showtimeId} ✕
                </button>
            )}

            {activeCount > 0 && (
                <button type="button" onClick={onClear} className="px-2 py-2 text-sm text-slate-400 hover:text-amber-300">
                    Clear filters ({activeCount})
                </button>
            )}
        </div>
    );
}