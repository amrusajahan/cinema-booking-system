import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useShowtimes } from '../hooks/useShowtimes';
import ErrorBanner from '../components/ErrorBanner';
import { formatDay, formatMoney, formatTime } from '../utils/format';
import Poster from "../components/Poster.jsx";

function dateKey(iso) {
    const date = new Date(iso);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

function groupByMovie(showtimes) {
    const groups = new Map();
    for (const st of showtimes) {
        if (!groups.has(st.movieId)) groups.set(st.movieId, { movie: st, showtimes: [] });
        groups.get(st.movieId).showtimes.push(st);
    }
    return [...groups.values()];
}

function MovieShowtimes({ movie, showtimes }) {
    const [selectedDate, setSelectedDate] = useState('');
    const [selectedTimeId, setSelectedTimeId] = useState('');
    const dates = [...new Map(showtimes.map((st) => [dateKey(st.startsAt), st])).entries()];
    const timesForDate = selectedDate
        ? showtimes.filter((st) => dateKey(st.startsAt) === selectedDate)
        : [];
    const selectedShowtime = timesForDate.find((st) => String(st.id) === selectedTimeId);

    return (
        <article className="flex overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60 transition hover:border-slate-700">
            <Poster url={movie.posterUrl} title={movie.movieTitle} seed={movie.movieId}
                    className="aspect-[2/3] w-28 shrink-0 sm:w-36" />

            <div className="flex min-w-0 flex-1 flex-col gap-4 p-4 sm:p-5">
                <div>
                    <h2 className="text-xl font-bold">{movie.movieTitle}</h2>
                    <p className="text-sm text-slate-400">{movie.durationMinutes} min · {movie.hallName}</p>
                </div>

                <div className="space-y-3">
                    <div>
                        <label htmlFor={`date-${movie.movieId}`} className="mb-1 block text-sm font-medium text-slate-300">
                            Select Date
                        </label>
                        <select
                            id={`date-${movie.movieId}`}
                            value={selectedDate}
                            onChange={(event) => {
                                setSelectedDate(event.target.value);
                                setSelectedTimeId('');
                            }}
                            className="w-full rounded-lg border border-slate-700 bg-slate-800 px-3 py-2 text-sm text-slate-100 outline-none focus:border-amber-400 focus:ring-2 focus:ring-amber-400/30"
                        >
                            <option value="">Select Date</option>
                            {dates.map(([key, showtime]) => (
                                <option key={key} value={key}>{formatDay(showtime.startsAt)}</option>
                            ))}
                        </select>
                    </div>

                    {selectedDate && (
                        <div>
                            <label htmlFor={`time-${movie.movieId}`} className="mb-1 block text-sm font-medium text-slate-300">
                                Select Time
                            </label>
                            <select
                                id={`time-${movie.movieId}`}
                                value={selectedTimeId}
                                onChange={(event) => setSelectedTimeId(event.target.value)}
                                className="w-full rounded-lg border border-slate-700 bg-slate-800 px-3 py-2 text-sm text-slate-100 outline-none focus:border-amber-400 focus:ring-2 focus:ring-amber-400/30"
                            >
                                <option value="">Select Time</option>
                                {timesForDate.map((st) => (
                                    <option key={st.id} value={st.id}>
                                        {formatTime(st.startsAt)} · {st.hallName} · {formatMoney(st.basePrice)}
                                    </option>
                                ))}
                            </select>
                        </div>
                    )}

                    {selectedShowtime && (
                        <Link
                            to={`/showtimes/${selectedShowtime.id}`}
                            className="block rounded-xl bg-amber-400 px-4 py-2 text-center font-semibold text-slate-900 transition hover:bg-amber-300"
                        >
                            Book Ticket
                        </Link>
                    )}
                </div>
            </div>
        </article>
    );
}

function Skeleton() {
    return (
        <div className="animate-pulse rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
            <div className="mb-4 h-40 rounded-xl bg-slate-800" />
            <div className="mb-2 h-5 w-2/3 rounded bg-slate-800" />
            <div className="h-4 w-1/3 rounded bg-slate-800" />
        </div>
    );
}

export default function ShowtimesPage() {
    const { showtimes, loading, error, retry } = useShowtimes();

    return (
        <section>
            <h1 className="mb-1 text-3xl font-bold">Now showing</h1>
            <p className="mb-8 text-slate-400">Choose a movie, date, and time to select your seats.</p>

            {error && <ErrorBanner title="Couldn't load showtimes" message={error.message} onRetry={retry} />}

            {loading && (
                <div className="grid gap-6 sm:grid-cols-2"><Skeleton /><Skeleton /></div>
            )}

            {showtimes?.length === 0 && (
                <p className="rounded-xl border border-dashed border-slate-700 p-8 text-center text-slate-400">
                    No upcoming showtimes right now. Check back soon!
                </p>
            )}

            <div className="grid gap-6 sm:grid-cols-2">
                {showtimes && groupByMovie(showtimes).map(({ movie, showtimes: times }) => (
                    <MovieShowtimes key={movie.movieId} movie={movie} showtimes={times} />
                ))}
            </div>
        </section>
    );
}