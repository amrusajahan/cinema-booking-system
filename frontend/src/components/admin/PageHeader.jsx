export default function PageHeader({ title, subtitle, actionLabel, onAction }) {
    return (
        <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
            <div>
                <h1 className="text-3xl font-bold">{title}</h1>
                {subtitle && <p className="text-slate-400">{subtitle}</p>}
            </div>
            {actionLabel && (
                <button onClick={onAction}
                        className="rounded-xl bg-amber-400 px-4 py-2 text-sm font-semibold text-slate-900 transition hover:bg-amber-300">
                    {actionLabel}
                </button>
            )}
        </div>
    );
}