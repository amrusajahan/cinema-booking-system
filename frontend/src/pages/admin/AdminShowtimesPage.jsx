import { useCallback, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { deleteShowtime, listAllShowtimes, listUpcomingShowtimes } from '../../api/adminShowtimesApi';
import { listHalls } from '../../api/adminHallsApi';
import { listMovies } from '../../api/adminMoviesApi';
import ErrorBanner from '../../components/ErrorBanner';
import ConfirmDialog from '../../components/admin/ConfirmDialog';
import PageHeader from '../../components/admin/PageHeader';
import ShowtimeFormModal from '../../components/admin/ShowtimeFormModal';
import { useToast } from '../../components/admin/Toast';
import { useAdminList } from '../../hooks/useAdminList';
import { localDayKey } from '../../utils/datetime';
import { formatDay, formatMoney, formatTime } from '../../utils/format';

const BADGES = {
    upcoming: 'bg-sky-500/15 text-sky-300',
    live: 'bg-emerald-500/15 text-emerald-300',
    finished: 'bg-slate-700/60 text-slate-400',
};
const BADGE_LABELS = { upcoming: 'Upcoming', live: 'In progress', finished: 'Finished' };

function statusOf(showtime, now) {
    if (now < new Date(showtime.startsAt)) return 'upcoming';
    if (now < new Date(showtime.endsAt)) return 'live';
    return 'finished';
}

function groupByDay(showtimes) {
    const groups = new Map();
    for (const st of showtimes) {
        const key = localDayKey(st.startsAt);
        if (!groups.has(key)) groups.set(key, { label: formatDay(st.startsAt), items: [] });
        groups.get(key).items.push(st);
    }
    return [...groups.entries()];
}

export default function AdminShowtimesPage() {
    const [includePast, setIncludePast] = useState(false);
    const { items: showtimes, loading, error, reload } =
        useAdminList(includePast ? listAllShowtimes : listUpcomingShowtimes);
    const { items: movies } = useAdminList(listMovies);
    const { items: halls } = useAdminList(listHalls);
    const toast = useToast();

    const [editing, setEditing] = useState(undefined);   // undefined = closed, null = "schedule", object = "edit"
    const [deleting, setDeleting] = useState(null);
    const [deleteBusy, setDeleteBusy] = useState(false);
    const closeForm = useCallback(() => setEditing(undefined), []);

    const days = useMemo(() => (showtimes ? groupByDay(showtimes) : []), [showtimes]);
    const now = new Date();
    const canSchedule = Boolean(movies?.length && halls?.length);

    function handleSaved(saved, wasEditing) {
        setEditing(undefined);
        toast.success(`${wasEditing ? 'Updated' : 'Scheduled'} “${saved.movieTitle}” at ${formatTime(saved.startsAt)}`);
        reload();
    }

    async function confirmDelete() {
        setDeleteBusy(true);
        try {
            await deleteShowtime(deleting.id);
            toast.success('Showtime deleted');
            reload();
        } catch (err) {
            toast.error(err.message);
        } finally {
            setDeleteBusy(false);
            setDeleting(null);
        }
    }

    return (
        <section>
            <PageHeader title="Showtimes" subtitle="What plays, where, and when."
                        actionLabel={canSchedule ? 'Schedule showtime' : undefined} onAction={() => setEditing(null)} />

            {!canSchedule && movies && halls && (
                <p className="mb-4 rounded-xl border border-dashed border-slate-700 p-4 text-sm text-slate-400">
                    Add at least one movie and one hall before scheduling showtimes.
                </p>
            )}

            <label className="mb-4 inline-flex cursor-pointer items-center gap-2 text-sm text-slate-400">
                <input type="checkbox" checked={includePast} onChange={(e) => setIncludePast(e.target.checked)}
                       className="h-4 w-4 accent-amber-400" />
                Show finished showtimes
            </label>

            {error && <div className="mb-4"><ErrorBanner title="Couldn't load showtimes" message={error.message} onRetry={reload} /></div>}

            {loading && <div className="h-40 animate-pulse rounded-2xl bg-slate-900/60" />}

            {showtimes?.length === 0 && (
                <p className="rounded-xl border border-dashed border-slate-700 p-8 text-center text-slate-400">
                    Nothing scheduled. Use “Schedule showtime” to add one.
                </p>
            )}

            <div className="space-y-8">
                {days.map(([key, day]) => (
                    <div key={key}>
                        <h2 className="mb-2 text-sm font-semibold uppercase tracking-wide text-slate-500">{day.label}</h2>
                        <ul className="divide-y divide-slate-800 overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/40">
                            {day.items.map((st) => {
                                const status = statusOf(st, now);
                                const pct = st.totalSeats ? Math.round((st.bookedSeats / st.totalSeats) * 100) : 0;
                                return (
                                    <li key={st.id} className="flex flex-wrap items-center gap-x-6 gap-y-3 p-4">
                                        <div className="w-28 shrink-0">
                                            <p className="font-semibold">{formatTime(st.startsAt)}</p>
                                            <p className="text-xs text-slate-500">until {formatTime(st.endsAt)}</p>
                                        </div>

                                        <div className="min-w-40 flex-1">
                                            <p className="font-medium">{st.movieTitle}</p>
                                            <p className="text-sm text-slate-400">{st.hallName} · {formatMoney(st.basePrice)}</p>
                                        </div>

                                        <div className="w-36">
                                            <div className="mb-1 flex justify-between text-xs text-slate-400">
                                                <Link to={`/admin/bookings?showtimeId=${st.id}`} className="hover:text-amber-300 hover:underline">
                                                    {st.bookedSeats} / {st.totalSeats} seats
                                                </Link>
                                                <span>{pct}%</span>
                                            </div>
                                            <div className="h-1.5 overflow-hidden rounded-full bg-slate-800"
                                                 role="progressbar" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100}
                                                 aria-label="Seats booked">
                                                <div className="h-full rounded-full bg-amber-400" style={{ width: `${pct}%` }} />
                                            </div>
                                        </div>

                                        <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${BADGES[status]}`}>{BADGE_LABELS[status]}</span>

                                        <div className="ml-auto flex gap-1">
                                            <button onClick={() => setEditing(st)} disabled={status !== 'upcoming'}
                                                    aria-label={`Edit ${st.movieTitle} at ${formatTime(st.startsAt)}`}
                                                    className="rounded-lg px-3 py-1 text-sm text-slate-300 hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent">
                                                Edit
                                            </button>
                                            <button onClick={() => setDeleting(st)} disabled={st.bookedSeats > 0}
                                                    title={st.bookedSeats > 0 ? 'This showtime has bookings' : undefined}
                                                    aria-label={`Delete ${st.movieTitle} at ${formatTime(st.startsAt)}`}
                                                    className="rounded-lg px-3 py-1 text-sm text-rose-300 hover:bg-rose-500/10 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent">
                                                Delete
                                            </button>
                                        </div>
                                    </li>
                                );
                            })}
                        </ul>
                    </div>
                ))}
            </div>

            {editing !== undefined && movies && halls && (
                <ShowtimeFormModal showtime={editing} movies={movies} halls={halls} onClose={closeForm} onSaved={handleSaved} />
            )}

            {deleting && (
                <ConfirmDialog
                    title="Delete showtime?"
                    message={`“${deleting.movieTitle}” at ${formatDay(deleting.startsAt)}, ${formatTime(deleting.startsAt)} will be removed.`}
                    busy={deleteBusy}
                    onConfirm={confirmDelete}
                    onCancel={() => setDeleting(null)}
                />
            )}
        </section>
    );
}