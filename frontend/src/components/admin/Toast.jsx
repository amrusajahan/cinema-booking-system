import { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';

const ToastContext = createContext(null);

const styles = {
    success: 'border-emerald-500/40 bg-emerald-950 text-emerald-100',
    error: 'border-rose-500/40 bg-rose-950 text-rose-100',
};

export function ToastProvider({ children }) {
    const [toasts, setToasts] = useState([]);
    const nextId = useRef(1);

    const dismiss = useCallback((id) => setToasts((all) => all.filter((t) => t.id !== id)), []);

    const push = useCallback((type, message) => {
        const id = nextId.current++;
        setToasts((all) => [...all, { id, type, message }]);
        setTimeout(() => dismiss(id), 5000);
    }, [dismiss]);

    // Stable identity, so components calling useToast() don't re-render when toasts come and go.
    const api = useMemo(() => ({
        success: (message) => push('success', message),
        error: (message) => push('error', message),
    }), [push]);

    return (
        <ToastContext.Provider value={api}>
            {children}
            <div aria-live="polite" className="fixed bottom-4 right-4 z-50 flex w-80 max-w-[calc(100vw-2rem)] flex-col gap-2">
                {toasts.map((t) => (
                    <div key={t.id} role={t.type === 'error' ? 'alert' : 'status'}
                         className={`flex items-start gap-3 rounded-xl border p-3 text-sm shadow-lg ${styles[t.type]}`}>
                        <p className="flex-1">{t.message}</p>
                        <button onClick={() => dismiss(t.id)} aria-label="Dismiss" className="opacity-60 hover:opacity-100">✕</button>
                    </div>
                ))}
            </div>
        </ToastContext.Provider>
    );
}

export function useToast() {
    const ctx = useContext(ToastContext);
    if (!ctx) throw new Error('useToast must be used inside <ToastProvider>');
    return ctx;
}