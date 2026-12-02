import { useState } from 'react';
import Spinner from './Spinner';
import { formatMoney, seatLabel } from '../utils/format';

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function Field({ id, label, error, ...inputProps }) {
    return (
        <div>
            <label htmlFor={id} className="mb-1 block text-sm font-medium text-slate-300">
                {label}
            </label>
            <input
                id={id}
                aria-invalid={Boolean(error)}
                className={`w-full rounded-lg border bg-slate-900 px-3 py-2 text-sm text-slate-100 placeholder-slate-500 outline-none transition focus:ring-2 ${
                    error ? 'border-rose-500 focus:ring-rose-500/40' : 'border-slate-700 focus:border-amber-400 focus:ring-amber-400/30'
                }`}
                {...inputProps}
            />
            {error && <p className="mt-1 text-xs text-rose-400">{error}</p>}
        </div>
    );
}

export default function BookingPanel({ selectedSeats, submitting, serverFieldErrors = {}, onRemoveSeat, onSubmit }) {
    const [name, setName] = useState('');
    const [email, setEmail] = useState('');
    const [touched, setTouched] = useState(false);

    const clientErrors = {};
    if (!name.trim()) clientErrors.customerName = 'Please enter your name';
    if (!EMAIL_RE.test(email.trim())) clientErrors.customerEmail = 'Enter a valid email address';
    const errors = touched ? { ...serverFieldErrors, ...clientErrors } : serverFieldErrors;

    // Display-only total. The server recalculates the real price from its own data.
    const total = selectedSeats.reduce((sum, seat) => sum + seat.price, 0);

    function handleSubmit(event) {
        event.preventDefault();                      // stop the browser's full-page form submit
        setTouched(true);
        if (selectedSeats.length === 0 || Object.keys(clientErrors).length > 0) return;
        onSubmit({ customerName: name.trim(), customerEmail: email.trim() });
    }

    return (
        <form onSubmit={handleSubmit} noValidate className="space-y-5 rounded-2xl border border-slate-800 bg-slate-900/60 p-5 backdrop-blur">
            <h2 className="text-lg font-semibold">Your tickets</h2>

            {selectedSeats.length === 0 ? (
                <p className="rounded-lg border border-dashed border-slate-700 p-4 text-center text-sm text-slate-400">
                    Pick your seats from the map to get started.
                </p>
            ) : (
                <ul className="flex flex-wrap gap-2">
                    {selectedSeats.map((seat) => (
                        <li key={seat.id}>
                            <button
                                type="button"
                                onClick={() => onRemoveSeat(seat.id)}
                                aria-label={`Remove seat ${seatLabel(seat)}`}
                                className="group flex items-center gap-1 rounded-full bg-amber-400/15 px-3 py-1 text-sm font-medium text-amber-300 hover:bg-rose-500/20 hover:text-rose-300"
                            >
                                {seatLabel(seat)}
                                <span className="text-xs opacity-60 group-hover:opacity-100">✕</span>
                            </button>
                        </li>
                    ))}
                </ul>
            )}

            {errors.seatIds && <p className="text-xs text-rose-400">{errors.seatIds}</p>}

            <div className="flex items-baseline justify-between border-t border-slate-800 pt-4">
        <span className="text-sm text-slate-400">
          {selectedSeats.length} {selectedSeats.length === 1 ? 'seat' : 'seats'}
        </span>
                <span className="text-2xl font-bold text-amber-300">{formatMoney(total)}</span>
            </div>

            <Field id="name" label="Full name" placeholder="Ana Perera" autoComplete="name"
                   value={name} onChange={(e) => setName(e.target.value)} error={errors.customerName} />
            <Field id="email" label="Email" type="email" placeholder="ana@example.com" autoComplete="email"
                   value={email} onChange={(e) => setEmail(e.target.value)} error={errors.customerEmail} />

            <button
                type="submit"
                disabled={submitting || selectedSeats.length === 0}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-amber-400 px-4 py-3 font-semibold text-slate-900 transition hover:bg-amber-300 disabled:cursor-not-allowed disabled:bg-slate-700 disabled:text-slate-400"
            >
                {submitting ? (<><Spinner /> Booking…</>) : 'Confirm booking'}
            </button>
        </form>
    );
}