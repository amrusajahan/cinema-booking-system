import Modal from './Modal';
import Spinner from '../Spinner';

export default function ConfirmDialog({ title, message, confirmLabel = 'Delete', busy = false, onConfirm, onCancel }) {
    return (
        <Modal title={title} onClose={busy ? () => {} : onCancel}>
            <p className="text-sm text-slate-300">{message}</p>
            <div className="mt-6 flex justify-end gap-3">
                {/* autoFocus on the SAFE option: pressing Enter by reflex shouldn't destroy data */}
                <button autoFocus onClick={onCancel} disabled={busy}
                        className="rounded-xl bg-slate-800 px-4 py-2 text-sm font-medium hover:bg-slate-700 disabled:opacity-50">
                    Cancel
                </button>
                <button onClick={onConfirm} disabled={busy}
                        className="flex items-center gap-2 rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-400 disabled:opacity-60">
                    {busy && <Spinner className="h-4 w-4" />} {confirmLabel}
                </button>
            </div>
        </Modal>
    );
}