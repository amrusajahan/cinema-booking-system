export default function Pagination({ page, totalPages, totalItems, size, onPage }) {
    if (totalItems === 0) return null;
    const first = page * size + 1;
    const last = Math.min(totalItems, (page + 1) * size);
    const btn = 'rounded-lg border border-slate-700 px-3 py-1.5 text-sm hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent';

    return (
        <nav aria-label="Pagination" className="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm text-slate-400">
            <p>{first}–{last} of {totalItems}</p>
            <div className="flex items-center gap-3">
                <button className={btn} disabled={page <= 0} onClick={() => onPage(page - 1)}>← Previous</button>
                <span>Page {page + 1} of {totalPages}</span>
                <button className={btn} disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>Next →</button>
            </div>
        </nav>
    );
}