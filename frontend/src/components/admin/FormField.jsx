export default function FormField({ id, label, error, hint, multiline = false, as, children, ...props }) {
    const Tag = as ?? (multiline ? 'textarea' : 'input');
    return (
        <div>
            <label htmlFor={id} className="mb-1 block text-sm font-medium text-slate-300">{label}</label>
            <Tag
                id={id}
                aria-invalid={Boolean(error)}
                className={`w-full rounded-lg border bg-slate-950 px-3 py-2 text-sm text-slate-100 placeholder-slate-500 outline-none transition focus:ring-2 disabled:cursor-not-allowed disabled:opacity-50 ${
                    error ? 'border-rose-500 focus:ring-rose-500/40' : 'border-slate-700 focus:border-amber-400 focus:ring-amber-400/30'
                }`}
                {...props}
            >
                {children}
            </Tag>
            {error ? <p className="mt-1 text-xs text-rose-400">{error}</p>
                : hint ? <p className="mt-1 text-xs text-slate-500">{hint}</p> : null}
        </div>
    );
}