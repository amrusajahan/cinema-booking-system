export default function StatCard({ label, value, hint, loading = false }) {
    return (
        <div role="group" aria-label={label} className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
            <p className="text-sm text-slate-400">{label}</p>
            {loading
                ? <div className="mt-3 h-8 w-24 animate-pulse rounded bg-slate-800" />
                : <p className="mt-2 text-3xl font-bold">{value}</p>}
            {hint && !loading && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
        </div>
    );
}