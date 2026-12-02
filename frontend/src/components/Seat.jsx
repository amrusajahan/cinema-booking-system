import { seatLabel } from '../utils/format';

export default function Seat({ seat, selected, highlighted, onToggle }) {
    const label = seatLabel(seat);
    const state = seat.booked ? 'booked' : selected ? 'selected' : 'available';

    const styles = {
        booked: 'cursor-not-allowed border-slate-800 bg-slate-800 text-slate-600',
        selected: 'scale-110 border-amber-300 bg-amber-400 text-slate-900 shadow-lg shadow-amber-500/40',
        available:
            seat.type === 'PREMIUM'
                ? 'border-violet-400 bg-violet-600 text-white hover:bg-violet-500'
                : 'border-slate-500 bg-slate-600 text-slate-100 hover:-translate-y-0.5 hover:bg-slate-500',
    };

    return (
        <button
            type="button"
            disabled={seat.booked}
            aria-pressed={selected}
            aria-label={`Seat ${label}, ${state}`}
            title={seat.booked ? `${label} is taken` : `${label} · ${seat.price}`}
            onClick={() => onToggle(seat.id)}
            className={[
                'h-10 w-10 rounded-t-xl rounded-b-md border text-xs font-semibold transition duration-150',
                'focus-visible:ring-2 focus-visible:ring-amber-300 focus-visible:ring-offset-2 focus-visible:ring-offset-slate-950',
                styles[state],
                highlighted ? 'animate-pulse ring-2 ring-rose-500' : '',
            ].join(' ')}
        >
            {seat.booked ? '✕' : label}
        </button>
    );
}