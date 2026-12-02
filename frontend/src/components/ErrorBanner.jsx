const variants = {
    error: 'border-rose-500/40 bg-rose-500/10 text-rose-100',
    warning: 'border-amber-500/40 bg-amber-500/10 text-amber-100',
};

export default function ErrorBanner({ title, message, variant = 'error', onRetry, onDismiss }) {
    return (
        <div role="alert" className={`flex items-start gap-3 rounded-xl border p-4 ${variants[variant]}`}>
            <div className="flex-1">
                {title && <p className="font-semibold">{title}</p>}
                <p className="text-sm opacity-90">{message}</p>
            </div>
            {onRetry && (
                <button onClick={onRetry} className="rounded-lg bg-white/10 px-3 py-1 text-sm font-medium hover:bg-white/20">
                    Try again
                </button>
            )}
            {onDismiss && (
                <button onClick={onDismiss} className="rounded-lg bg-white/10 px-3 py-1 text-sm font-medium hover:bg-white/20">
                    Got it
                </button>
            )}
        </div>
    );
}