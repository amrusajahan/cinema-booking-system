import { useState } from 'react';
import { createShowtime, updateShowtime } from '../../api/adminShowtimesApi';
import { isoToLocalInput, localInputToIso, toLocalInputValue } from '../../utils/datetime';
import { formatTime } from '../../utils/format';
import ErrorBanner from '../ErrorBanner';
import Spinner from '../Spinner';
import FormField from './FormField';
import Modal from './Modal';

const PRICE_RE = /^\d{1,8}(\.\d{1,2})?$/;

export default function ShowtimeFormModal({ showtime, movies, halls, onClose, onSaved }) {
    const editing = Boolean(showtime);
    const locked = (showtime?.bookedSeats ?? 0) > 0;   // seats sold: movie, hall and time are frozen

    const [movieId, setMovieId] = useState(showtime ? String(showtime.movieId) : '');
    const [hallId, setHallId] = useState(showtime ? String(showtime.hallId) : halls.length === 1 ? String(halls[0].id) : '');
    const [start, setStart] = useState(showtime ? isoToLocalInput(showtime.startsAt) : '');
    const [price, setPrice] = useState(showtime ? String(showtime.basePrice) : '12.50');
    const [touched, setTouched] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [serverError, setServerError] = useState(null);

    // ---- derived ----
    const movie = movies.find((m) => String(m.id) === movieId);
    const startDate = start ? new Date(start) : null;   // local wall-clock, parsed as local
    const filmEnds = startDate && movie ? new Date(startDate.getTime() + movie.durationMinutes * 60_000) : null;

    const clientErrors = {};
    if (!movieId) clientErrors.movieId = 'Choose a movie';
    if (!hallId) clientErrors.hallId = 'Choose a hall';
    if (!startDate || Number.isNaN(startDate.getTime())) clientErrors.startsAt = 'Pick a start date and time';
    else if (!locked && startDate <= new Date()) clientErrors.startsAt = 'Start time must be in the future';
    if (!PRICE_RE.test(price.trim())) clientErrors.basePrice = 'Enter a price like 12.50';

    const errors = { ...(serverError?.fieldErrors ?? {}), ...(touched ? clientErrors : {}) };
    const generalError = serverError && Object.keys(serverError.fieldErrors ?? {}).length === 0 ? serverError : null;

    async function handleSubmit(event) {
        event.preventDefault();
        setTouched(true);
        if (Object.keys(clientErrors).length > 0) return;

        setSubmitting(true);
        setServerError(null);
        const payload = {
            movieId: Number(movieId),
            hallId: Number(hallId),
            startsAt: localInputToIso(start),   // local wall-clock -> UTC instant, only at the API boundary
            basePrice: Number(price),
        };
        try {
            const saved = editing ? await updateShowtime(showtime.id, payload) : await createShowtime(payload);
            onSaved(saved, editing);
        } catch (err) {
            setServerError(err);
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <Modal title={editing ? 'Edit showtime' : 'Schedule showtime'} onClose={onClose}>
            <form onSubmit={handleSubmit} noValidate className="space-y-4">
                {generalError && <ErrorBanner message={generalError.message} />}
                {locked && (
                    <p className="rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-sm text-amber-200">
                        {showtime.bookedSeats} {showtime.bookedSeats === 1 ? 'seat is' : 'seats are'} booked, so only the price can change.
                    </p>
                )}

                <FormField id="st-movie" label="Movie" as="select" value={movieId} disabled={locked}
                           onChange={(e) => setMovieId(e.target.value)} error={errors.movieId}>
                    <option value="">Select a movie…</option>
                    {movies.map((m) => <option key={m.id} value={m.id}>{m.title} ({m.durationMinutes} min)</option>)}
                </FormField>

                <FormField id="st-hall" label="Hall" as="select" value={hallId} disabled={locked}
                           onChange={(e) => setHallId(e.target.value)} error={errors.hallId}>
                    <option value="">Select a hall…</option>
                    {halls.map((h) => <option key={h.id} value={h.id}>{h.name} ({h.seatCount} seats)</option>)}
                </FormField>

                <FormField id="st-start" label="Starts" type="datetime-local" value={start} disabled={locked}
                           min={toLocalInputValue(new Date())} onChange={(e) => setStart(e.target.value)}
                           error={errors.startsAt}
                           hint={filmEnds ? `Film ends about ${formatTime(filmEnds)}. The hall is held a little longer for cleaning.`
                               : 'In your local time'} />

                <FormField id="st-price" label="Base price" inputMode="decimal" value={price}
                           onChange={(e) => setPrice(e.target.value)} error={errors.basePrice}
                           hint="Premium seats add their surcharge on top." />

                <div className="flex justify-end gap-3 pt-2">
                    <button type="button" onClick={onClose}
                            className="rounded-xl bg-slate-800 px-4 py-2 text-sm font-medium hover:bg-slate-700">Cancel</button>
                    <button type="submit" disabled={submitting}
                            className="flex items-center gap-2 rounded-xl bg-amber-400 px-4 py-2 text-sm font-semibold text-slate-900 hover:bg-amber-300 disabled:opacity-60">
                        {submitting && <Spinner className="h-4 w-4" />} Save showtime
                    </button>
                </div>
            </form>
        </Modal>
    );
}