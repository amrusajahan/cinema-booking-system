import { Link } from 'react-router-dom';
import { useShowtimes } from '../hooks/useShowtimes';
import ErrorBanner from '../components/ErrorBanner';
import { formatDay, formatMoney, formatTime } from '../utils/format';

// Full class names (not built dynamically) so Tailwind can detect them.
const posterGradients = [
    'from-indigo-500 to-purple-800',
    'from-rose-500 to-orange-600',
    'from-emerald-500 to-teal-800',
    'from-sky-500 to-blue-800',
];

function groupByMovie(showtimes) {
    const groups = new Map();
    for (const st of showtimes) {
        if (!groups.has(st.movieId)) groups.set(st.movieId, { movie: st, showtimes: [] });
        groups.get(st.movieId).showtimes.push(st);
    }
    return [...groups.values()];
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
            <p className="mb-8 text-slate-400">Choose a movie and pick a time to select your seats.</p>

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
                    <article key={movie.movieId} className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60 transition hover:border-slate-700">
                        <div className={`flex h-40 items-end bg-linear-to-br p-5 ${posterGradients[movie.movieId % posterGradients.length]}`}>
                            <h2 className="text-2xl font-bold drop-shadow">{movie.movieTitle}</h2>
                        </div>
                        <div className="space-y-4 p-5">
                            <p className="text-sm text-slate-400">{movie.durationMinutes} min · {movie.hallName}</p>
                            <div className="flex flex-wrap gap-2">
                                {times.map((st) => (
                                    <Link
                                        key={st.id}
                                        to={`/showtimes/${st.id}`}
                                        className="rounded-xl border border-slate-700 bg-slate-800 px-3 py-2 text-center transition hover:border-amber-400 hover:bg-slate-700"
                                    >
                                        <span className="block text-xs text-slate-400">{formatDay(st.startsAt)}</span>
                                        <span className="block font-semibold">{formatTime(st.startsAt)}</span>
                                        <span className="block text-xs text-amber-300">{formatMoney(st.basePrice)}</span>
                                    </Link>
                                ))}
                            </div>
                        </div>
                    </article>
                ))}
            </div>
        </section>
    );
}