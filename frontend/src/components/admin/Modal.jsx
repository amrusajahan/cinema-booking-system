import { useEffect, useRef } from 'react';

export default function Modal({ title, onClose, children, wide = false }) {
    const panelRef = useRef(null);
    const closeRef = useRef(onClose);

    // Keep the latest onClose without re-running the effect below (see "Concepts": it would steal focus).
    useEffect(() => { closeRef.current = onClose; });

    useEffect(() => {
        const onKey = (e) => { if (e.key === 'Escape') closeRef.current(); };
        document.addEventListener('keydown', onKey);
        const previousOverflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';                 // no background scrolling behind the dialog
        panelRef.current?.querySelector('input:not([disabled]), textarea, select')?.focus();
        return () => {
            document.removeEventListener('keydown', onKey);
            document.body.style.overflow = previousOverflow;
        };
    }, []);

    return (
        <div
            className="fixed inset-0 z-40 flex items-end justify-center bg-black/60 p-4 sm:items-center"
            // mousedown (not click): selecting text and releasing outside shouldn't close the dialog
            onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}
        >
            <div
                ref={panelRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby="modal-title"
                className={`max-h-[90vh] w-full overflow-y-auto rounded-2xl border border-slate-700 bg-slate-900 shadow-2xl ${wide ? 'max-w-2xl' : 'max-w-md'}`}
            >
                <div className="flex items-center justify-between border-b border-slate-800 px-5 py-4">
                    <h2 id="modal-title" className="text-lg font-semibold">{title}</h2>
                    <button onClick={onClose} aria-label="Close" className="rounded-lg px-2 py-1 text-slate-400 hover:bg-slate-800 hover:text-slate-100">✕</button>
                </div>
                <div className="p-5">{children}</div>
            </div>
        </div>
    );
}