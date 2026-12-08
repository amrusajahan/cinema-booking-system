const STYLES = {
    CONFIRMED: 'bg-emerald-500/15 text-emerald-300',
    PENDING: 'bg-amber-500/15 text-amber-300',
    CANCELLED: 'bg-rose-500/15 text-rose-300',
};
const LABELS = { CONFIRMED: 'Confirmed', PENDING: 'Pending', CANCELLED: 'Cancelled' };

export default function StatusBadge({ status }) {
    return (
        <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${STYLES[status] ?? 'bg-slate-700 text-slate-300'}`}>
      {LABELS[status] ?? status}
    </span>
    );
}