import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { createBooking } from '../api/bookingsApi';
import { ApiError } from '../api/httpClient';
import { useSeatMap } from '../hooks/useSeatMap';
import BookingConfirmation from '../components/BookingConfirmation';
import BookingPanel from '../components/BookingPanel';
import ErrorBanner from '../components/ErrorBanner';
import SeatGrid from '../components/SeatGrid';
import Spinner from '../components/Spinner';
import { formatDay, formatTime, seatLabel } from '../utils/format';

const MAX_SEATS = 10;   // keep in sync with the backend's @Size(max = 10)

export default function SeatSelectionPage() {
    const { showtimeId } = useParams();
    const { seatMap, loading, error, refresh } = useSeatMap(showtimeId);

    const [selectedIds, setSelectedIds] = useState(() => new Set());
    const [submitting, setSubmitting] = useState(false);
    const [submitError, setSubmitError] = useState(null);
    const [confirmation, setConfirmation] = useState(null);
    const [limitHit, setLimitHit] = useState(false);

    // ---- Derived state: computed every render from the server's latest map + the user's picks ----
    const seats = seatMap?.seats ?? [];
    const selectedSeats = seats.filter((s) => selectedIds.has(s.id) && !s.booked);
    const lostSeats = seats.filter((s) => selectedIds.has(s.id) && s.booked);   // someone else got them
    const highlightedIds = new Set(lostSeats.map((s) => s.id));

    function dropLostSeats() {
        setSelectedIds((prev) => {
            const next = new Set(prev);
            lostSeats.forEach((s) => next.delete(s.id));
            return next;
        });
    }

    function toggleSeat(seatId) {
        setLimitHit(false);
        setSubmitError(null);
        setSelectedIds((prev) => {
            const next = new Set(prev);
            // forget seats that were taken meanwhile, then toggle the clicked one
            lostSeats.forEach((s) => next.delete(s.id));
            if (next.has(seatId)) {
                next.delete(seatId);
            } else if (next.size >= MAX_SEATS) {
                setLimitHit(true);
            } else {
                next.add(seatId);
            }
            return next;
        });
    }

    async function handleSubmit({ customerName, customerEmail }) {
        setSubmitting(true);
        setSubmitError(null);
        try {
            const booking = await createBooking({
                showtimeId: Number(showtimeId),
                customerName,
                customerEmail,
                seatIds: selectedSeats.map((s) => s.id),
            });
            setConfirmation(booking);
            setSelectedIds(new Set());
            refresh();                                   // show the newly taken seats right away
        } catch (err) {
            if (err instanceof ApiError && err.isConflict) {
                // Lost the race. Refetch the map: those seats now show up as booked, and
                // `lostSeats` above turns that into the warning banner + pulsing red seats.
                await refresh();
            } else {
                setSubmitError(err);
            }
        } finally {
            setSubmitting(false);
        }
    }

    // ---- Render ----
    if (loading) {
        return (
            <div className="flex items-center justify-center gap-3 py-24 text-slate-400">
                <Spinner className="h-6 w-6" /> Loading seats…
            </div>
        );
    }
    if (!seatMap) {
        return <ErrorBanner title="Couldn't load this showtime" message={error.message} onRetry={refresh} />;
    }

    return (
        <section className="space-y-6">
            <div>
                <Link to="/" className="text-sm text-slate-400 hover:text-amber-300">← All showtimes</Link>
                <h1 className="mt-2 text-3xl font-bold">{seatMap.movieTitle}</h1>
                <p className="text-slate-400">
                    {formatDay(seatMap.startsAt)} · {formatTime(seatMap.startsAt)} · {seatMap.hallName}
                </p>
            </div>

            {/* Background poll failed but we still have a map to show */}
            {error && (
                <ErrorBanner variant="warning" title="Connection problem"
                             message="Seat availability may be out of date. We'll keep trying." onRetry={refresh} />
            )}

            {confirmation ? (
                <BookingConfirmation
                    booking={confirmation}
                    seatMap={seatMap}
                    onBookMore={() => setConfirmation(null)}
                />
            ) : (
                <div className="grid gap-8 lg:grid-cols-[1fr_22rem]">
                    <div className="space-y-4">
                        {lostSeats.length > 0 && (
                            <ErrorBanner
                                variant="warning"
                                title="Too slow, someone beat you to it"
                                message={`Seat${lostSeats.length > 1 ? 's' : ''} ${lostSeats.map(seatLabel).join(', ')} ${lostSeats.length > 1 ? 'were' : 'was'} just booked by another customer. Please choose different seats.`}
                                onDismiss={dropLostSeats}
                            />
                        )}
                        {limitHit && (
                            <ErrorBanner variant="warning" message={`You can book up to ${MAX_SEATS} seats at a time.`} />
                        )}
                        {submitError && (
                            <ErrorBanner title="Booking failed" message={submitError.message} />
                        )}

                        <div className="rounded-2xl border border-slate-800 bg-slate-900/40 p-6">
                            <SeatGrid
                                seats={seats}
                                selectedIds={selectedIds}
                                highlightedIds={highlightedIds}
                                onToggle={toggleSeat}
                            />
                        </div>
                    </div>

                    <aside className="lg:sticky lg:top-6 lg:self-start">
                        <BookingPanel
                            selectedSeats={selectedSeats}
                            submitting={submitting}
                            serverFieldErrors={submitError?.fieldErrors}
                            onRemoveSeat={toggleSeat}
                            onSubmit={handleSubmit}
                        />
                    </aside>
                </div>
            )}
        </section>
    );
}