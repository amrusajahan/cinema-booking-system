import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getDashboard } from '../../api/adminDashboardApi';
import { useAuth } from '../../auth/AuthContext';
import ErrorBanner from '../../components/ErrorBanner';
import Spinner from '../../components/Spinner';
import OccupancyBar from '../../components/admin/OccupancyBar';
import RevenueChart from '../../components/admin/RevenueChart';
import StatCard from '../../components/admin/StatCard';
import StatusBadge from '../../components/admin/StatusBadge';
import { usePagedList } from '../../hooks/usePagedList';
import { browserTimeZone } from '../../utils/datetime';
import { formatDateTime, formatDay, formatMoney, formatTime } from '../../utils/format';

const RANGES = [7, 14, 30, 90];
const REFRESH_MS = 60_000;
const ZONE = browserTimeZone();   // computed once; the zone doesn't change while the page is open

function Panel({ title, action, children }) {
    return (
        <section className="rounded-2xl border border-slate-800 bg-slate-900/40 p-5">
            <div className="mb-4 flex items-center justify-between">
                <h2 className="font-semibold">{title}</h2>
                {action}
            </div>
            {children}
        </section>
    );
}

const Empty = ({ children }) => <p className="py-6 text-center text-sm text-slate-500">{children}</p>;

export default function DashboardPage() {
    const { user } = useAuth();
    const [days, setDays] = useState(14);
    const { data, loading, fetching, error, reload } = usePagedList(getDashboard, { days, zone: ZONE });

    // Keep the numbers fresh: every minute, and when the tab becomes visible again. Never while hidden.
    useEffect(() => {
        const refreshIfVisible = () => { if (!document.hidden) reload(); };
        const timer = setInterval(refreshIfVisible, REFRESH_MS);
        document.addEventListener('visibilitychange', refreshIfVisible);
        return () => {
            clearInterval(timer);
            document.removeEventListener('visibilitychange', refreshIfVisible);
        };
    }, [reload]);

    const s = data?.summary;
    const topRevenue = Math.max(1, ...(data?.topMovies ?? []).map((m) => Number(m.revenue)));

    return (
        <section className="space-y-6">
            <div className="flex flex-wrap items-end justify-between gap-4">
                <div>
                    <h1 className="text-3xl font-bold">Welcome back, {user.username} 👋</h1>
                    <p className="text-slate-400">How the theatre is doing. Days are in your time zone ({ZONE}).</p>
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    <div role="group" aria-label="Date range" className="flex overflow-hidden rounded-xl border border-slate-700">
                        {RANGES.map((n) => (
                            <button key={n} type="button" aria-pressed={days === n} onClick={() => setDays(n)}
                                    className={`px-3 py-1.5 text-sm transition ${
                                        days === n ? 'bg-amber-400 font-semibold text-slate-900' : 'text-slate-300 hover:bg-slate-800'}`}>
                                {n} days
                            </button>
                        ))}
                    </div>
                    <button type="button" onClick={reload} disabled={fetching}
                            className="flex items-center gap-2 rounded-xl border border-slate-700 px-3 py-1.5 text-sm hover:bg-slate-800 disabled:opacity-60">
                        {fetching && <Spinner className="h-4 w-4" />} Refresh
                    </button>
                    {data && <span className="text-xs text-slate-500">Updated {formatTime(data.generatedAt)}</span>}
                </div>
            </div>

            {/* A failed refresh keeps the last good numbers on screen and just warns */}
            {error && <ErrorBanner variant={data ? 'warning' : 'error'} title="Couldn't update the dashboard"
                                   message={error.message} onRetry={reload} />}

            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                <StatCard label="Revenue today" loading={loading} value={s && formatMoney(s.revenueToday)}
                          hint={s && `${s.ticketsToday} ${s.ticketsToday === 1 ? 'ticket' : 'tickets'}`} />
                <StatCard label={`Revenue (last ${days} days)`} loading={loading} value={s && formatMoney(s.revenueInRange)}
                          hint={s && `${s.bookingsInRange} bookings`} />
                <StatCard label={`Tickets sold (${days} days)`} loading={loading} value={s?.ticketsInRange}
                          hint={s && `${s.cancelledInRange} ${s.cancelledInRange === 1 ? 'booking' : 'bookings'} cancelled`} />
                <StatCard label="Upcoming fill rate" loading={loading} value={s && `${s.upcomingFillPercent}%`}
                          hint={s && `${s.upcomingShowtimes} shows in the next 7 days`} />
            </div>

            <Panel title={`Revenue, last ${days} days`}>
                {data ? <RevenueChart daily={data.daily} /> : <div className="h-56 animate-pulse rounded-xl bg-slate-800/60" />}
            </Panel>

            <div className="grid gap-6 lg:grid-cols-2">
                <Panel title="Upcoming shows" action={<Link to="/admin/showtimes" className="text-sm text-amber-300 hover:underline">All showtimes →</Link>}>
                    {!data && <div className="h-40 animate-pulse rounded-xl bg-slate-800/60" />}
                    {data?.upcoming.length === 0 && <Empty>No shows in the next 7 days.</Empty>}
                    <ul className="space-y-4">
                        {data?.upcoming.map((st) => (
                            <li key={st.id}>
                                <div className="mb-1 flex justify-between gap-3 text-sm">
                                    <Link to={`/admin/bookings?showtimeId=${st.id}`} className="font-medium hover:text-amber-300">{st.movieTitle}</Link>
                                    <span className="shrink-0 text-slate-400">{formatDay(st.startsAt)} · {formatTime(st.startsAt)}</span>
                                </div>
                                <OccupancyBar booked={st.bookedSeats} total={st.totalSeats} />
                            </li>
                        ))}
                    </ul>
                </Panel>

                <Panel title={`Top movies, last ${days} days`}>
                    {!data && <div className="h-40 animate-pulse rounded-xl bg-slate-800/60" />}
                    {data?.topMovies.length === 0 && <Empty>No sales yet.</Empty>}
                    <ol className="space-y-4">
                        {data?.topMovies.map((m, i) => (
                            <li key={m.movieId}>
                                <div className="mb-1 flex justify-between gap-3 text-sm">
                                    <span className="font-medium"><span className="mr-2 text-slate-500">{i + 1}.</span>{m.title}</span>
                                    <span className="shrink-0 text-slate-400">{m.tickets} tickets · {formatMoney(m.revenue)}</span>
                                </div>
                                <div className="h-1.5 overflow-hidden rounded-full bg-slate-800" aria-hidden="true">
                                    <div className="h-full rounded-full bg-violet-400" style={{ width: `${(Number(m.revenue) / topRevenue) * 100}%` }} />
                                </div>
                            </li>
                        ))}
                    </ol>
                </Panel>
            </div>

            <Panel title="Recent bookings" action={<Link to="/admin/bookings" className="text-sm text-amber-300 hover:underline">All bookings →</Link>}>
                {!data && <div className="h-32 animate-pulse rounded-xl bg-slate-800/60" />}
                {data?.recentBookings.length === 0 && <Empty>No bookings yet.</Empty>}
                <ul className="divide-y divide-slate-800">
                    {data?.recentBookings.map((b) => (
                        <li key={b.id}>
                            {/* Step 11's search understands "#12", so this deep-links to the booking */}
                            <Link to={`/admin/bookings?q=${encodeURIComponent(`#${b.id}`)}`}
                                  className="flex flex-wrap items-center gap-x-6 gap-y-1 py-3 hover:bg-slate-800/30">
                                <span className="w-14 font-mono text-sm text-amber-300">#{b.id}</span>
                                <span className="min-w-40 flex-1">
                  <span className="block font-medium">{b.customerName}</span>
                  <span className="block text-xs text-slate-500">{b.movieTitle} · {b.seats.length} {b.seats.length === 1 ? 'seat' : 'seats'}</span>
                </span>
                                <span className="text-sm text-slate-300">{formatMoney(b.totalAmount)}</span>
                                <StatusBadge status={b.status} />
                                <span className="text-xs text-slate-500">{formatDateTime(b.createdAt)}</span>
                            </Link>
                        </li>
                    ))}
                </ul>
            </Panel>
        </section>
    );
}