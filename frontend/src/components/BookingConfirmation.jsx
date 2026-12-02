import { Link } from 'react-router-dom';
import { formatDay, formatMoney, formatTime, seatLabel } from '../utils/format';

export default function BookingConfirmation({ booking, seatMap, onBookMore }) {
    return (
        <div className="mx-auto max-w-md overflow-hidden rounded-2xl border border-emerald-500/30 bg-slate-900">
            <div className="bg-emerald-500/10 p-6 text-center">
                <div className="mx-auto mb-3 flex h-14 w-14 items-center justify-center rounded-full bg-emerald-500 text-2xl text-white">✓</div>
                <h2 className="text-xl font-bold">You're all set!</h2>
                <p className="text-sm text-slate-400">Booking #{booking.id} · confirmation for {booking.customerEmail}</p>
            </div>

            <dl className="space-y-3 p-6 text-sm">
                <div className="flex justify-between"><dt className="text-slate-400">Movie</dt><dd className="font-medium">{seatMap.movieTitle}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-400">When</dt><dd className="font-medium">{formatDay(seatMap.startsAt)} · {formatTime(seatMap.startsAt)}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-400">Hall</dt><dd className="font-medium">{seatMap.hallName}</dd></div>
                <div className="flex justify-between"><dt className="text-slate-400">Seats</dt>
                    <dd className="font-medium">{booking.seats.map((s) => seatLabel(s)).join(', ')}</dd></div>
                <div className="flex justify-between border-t border-slate-800 pt-3 text-base"><dt>Total</dt><dd className="font-bold text-amber-300">{formatMoney(booking.totalAmount)}</dd></div>
            </dl>

            <div className="flex gap-3 p-6 pt-0">
                <button onClick={onBookMore} className="flex-1 rounded-xl bg-slate-800 px-4 py-2 text-sm font-medium hover:bg-slate-700">Book more seats</button>
                <Link to="/" className="flex-1 rounded-xl bg-amber-400 px-4 py-2 text-center text-sm font-semibold text-slate-900 hover:bg-amber-300">All showtimes</Link>
            </div>
        </div>
    );
}