import { useState } from 'react';
import { cancelBooking } from '../../api/adminBookingsApi';
import { formatDateTime, formatMoney, seatLabel } from '../../utils/format';
import ErrorBanner from '../ErrorBanner';
import Spinner from '../Spinner';
import Modal from './Modal';
import StatusBadge from './StatusBadge';

export default function BookingDetailModal({ booking, onClose, onCancelled, onStale }) {
    const [confirming, setConfirming] = useState(false);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState(null);

    const activeSeats = booking.seats.filter((s) => !s.released).length;

    async function handleCancel() {
        setBusy(true);
        setError(null);
        try {
            const updated = await cancelBooking(booking.id);
            setConfirming(false);
            onCancelled(updated);
        } catch (err) {
            setConfirming(false);
            setError(err);
            if (err.isConflict) onStale();   // e.g. another admin cancelled it first: refresh the list behind us
        } finally {
            setBusy(false);
        }
    }

    return (
        <Modal title={`Booking #${booking.id}`} onClose={onClose}>
            <div className="space-y-5">
                <div className="flex items-center justify-between">
                    <StatusBadge status={booking.status} />
                    <span className="text-xs text-slate-500">Booked {formatDateTime(booking.createdAt)}</span>
                </div>

                <dl className="space-y-2 text-sm">
                    <div className="flex justify-between gap-4"><dt className="text-slate-400">Customer</dt><dd className="font-medium">{booking.customerName}</dd></div>
                    <div className="flex justify-between gap-4"><dt className="text-slate-400">Email</dt>
                        <dd><a className="font-medium text-amber-300 hover:underline" href={`mailto:${booking.customerEmail}`}>{booking.customerEmail}</a></dd></div>
                    <div className="flex justify-between gap-4"><dt className="text-slate-400">Movie</dt><dd className="font-medium">{booking.movieTitle}</dd></div>
                    <div className="flex justify-between gap-4"><dt className="text-slate-400">When</dt><dd className="font-medium">{formatDateTime(booking.showtimeStartsAt)}</dd></div>
                    <div className="flex justify-between gap-4"><dt className="text-slate-400">Hall</dt><dd className="font-medium">{booking.hallName}</dd></div>
                </dl>

                <div>
                    <h3 className="mb-2 text-sm font-medium text-slate-300">Seats</h3>
                    <ul className="flex flex-wrap gap-2">
                        {booking.seats.map((seat) => (
                            <li key={seat.seatId}
                                className={`rounded-full px-3 py-1 text-sm ${
                                    seat.released ? 'bg-slate-800 text-slate-500 line-through' : 'bg-amber-400/15 text-amber-300'}`}>
                                {seatLabel(seat)} · {formatMoney(seat.price)}
                            </li>
                        ))}
                    </ul>
                </div>

                <div className="flex items-baseline justify-between border-t border-slate-800 pt-4">
                    <span className="text-sm text-slate-400">{booking.status === 'CANCELLED' ? 'Amount (not charged)' : 'Total'}</span>
                    <span className={`text-2xl font-bold ${booking.status === 'CANCELLED' ? 'text-slate-500 line-through' : 'text-amber-300'}`}>
            {formatMoney(booking.totalAmount)}
          </span>
                </div>

                {error && <ErrorBanner title="Couldn't cancel" message={error.message} />}

                {booking.status === 'CANCELLED' && (
                    <p className="rounded-lg border border-slate-800 bg-slate-950/60 p-3 text-sm text-slate-400">
                        Cancelled {booking.cancelledAt && formatDateTime(booking.cancelledAt)}. The seats were released.
                    </p>
                )}

                {booking.status !== 'CANCELLED' && !booking.cancellable && (
                    <p className="rounded-lg border border-slate-800 bg-slate-950/60 p-3 text-sm text-slate-400">
                        This showtime has already started, so the booking can no longer be cancelled.
                    </p>
                )}

                {booking.cancellable && !confirming && (
                    <button onClick={() => setConfirming(true)}
                            className="w-full rounded-xl border border-rose-500/40 px-4 py-2 text-sm font-semibold text-rose-300 hover:bg-rose-500/10">
                        Cancel booking
                    </button>
                )}

                {booking.cancellable && confirming && (
                    <div role="group" aria-label="Confirm cancellation" className="space-y-3 rounded-xl border border-rose-500/40 bg-rose-500/10 p-4">
                        <p className="text-sm text-rose-100">
                            Cancel this booking and release {activeSeats} {activeSeats === 1 ? 'seat' : 'seats'}? Customers will be able to book them again.
                        </p>
                        <div className="flex justify-end gap-3">
                            {/* autoFocus on the safe choice, as in ConfirmDialog */}
                            <button autoFocus onClick={() => setConfirming(false)} disabled={busy}
                                    className="rounded-xl bg-slate-800 px-4 py-2 text-sm font-medium hover:bg-slate-700 disabled:opacity-50">
                                Keep booking
                            </button>
                            <button onClick={handleCancel} disabled={busy}
                                    className="flex items-center gap-2 rounded-xl bg-rose-500 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-400 disabled:opacity-60">
                                {busy && <Spinner className="h-4 w-4" />} Yes, cancel booking
                            </button>
                        </div>
                    </div>
                )}
            </div>
        </Modal>
    );
}