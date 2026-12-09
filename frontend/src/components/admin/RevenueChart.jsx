import { niceMax } from '../../utils/chart';
import { formatDayKey, formatMoney, formatMoneyCompact } from '../../utils/format';

export default function RevenueChart({ daily }) {
    const values = daily.map((d) => Number(d.revenue));
    const total = values.reduce((sum, v) => sum + v, 0);

    if (total === 0) {
        return (
            <p className="rounded-xl border border-dashed border-slate-700 p-8 text-center text-sm text-slate-400">
                No sales in this period yet.
            </p>
        );
    }

    const max = niceMax(Math.max(...values));
    const labelEvery = Math.ceil(daily.length / 7);   // at most ~7 labels, whatever the range
    const best = daily.reduce((a, b) => (Number(b.revenue) > Number(a.revenue) ? b : a));

    return (
        <figure>
            {/* Visual layer: hidden from screen readers (they get the table below) */}
            <div className="flex gap-3" aria-hidden="true">
                <div className="flex h-48 flex-col justify-between text-right text-xs text-slate-500">
                    <span>{formatMoneyCompact(max)}</span>
                    <span>{formatMoneyCompact(max / 2)}</span>
                    <span>{formatMoneyCompact(0)}</span>
                </div>

                <div className="min-w-0 flex-1">
                    <div className="relative flex h-48 items-end gap-0.5 border-b border-slate-700 sm:gap-1">
                        <div className="pointer-events-none absolute inset-x-0 top-0 border-t border-dashed border-slate-800" />
                        <div className="pointer-events-none absolute inset-x-0 top-1/2 border-t border-dashed border-slate-800" />

                        {daily.map((d) => {
                            const value = Number(d.revenue);
                            const pct = value > 0 ? Math.max(2, (value / max) * 100) : 0;   // tiny sales stay visible
                            return (
                                <div key={d.date} className="group relative flex h-full flex-1 items-end">
                                    <div className="w-full rounded-t bg-amber-400/80 transition group-hover:bg-amber-300"
                                         style={{ height: `${pct}%` }} />
                                    <div className="pointer-events-none absolute left-1/2 z-10 mb-1 hidden -translate-x-1/2 whitespace-nowrap rounded-lg bg-slate-800 px-2 py-1 text-xs shadow-lg group-hover:block"
                                         style={{ bottom: `${pct}%` }}>
                                        {formatDayKey(d.date)} · {formatMoney(value)}
                                    </div>
                                </div>
                            );
                        })}
                    </div>

                    <div className="mt-2 flex gap-0.5 sm:gap-1">
                        {daily.map((d, i) => (
                            <div key={d.date} className="flex flex-1 justify-center">
                <span className="whitespace-nowrap text-[10px] text-slate-500">
                  {/* counted from the end, so "today" (the last bar) is always labelled */}
                    {(daily.length - 1 - i) % labelEvery === 0 ? formatDayKey(d.date) : ''}
                </span>
                            </div>
                        ))}
                    </div>
                </div>
            </div>

            <figcaption className="mt-4 text-sm text-slate-400">
                {formatMoney(total)} total · best day {formatDayKey(best.date)} ({formatMoney(best.revenue)})
            </figcaption>

            <table className="sr-only">
                <caption>Revenue per day</caption>
                <thead><tr><th scope="col">Day</th><th scope="col">Revenue</th><th scope="col">Bookings</th></tr></thead>
                <tbody>
                {daily.map((d) => (
                    <tr key={d.date}><th scope="row">{formatDayKey(d.date)}</th><td>{formatMoney(d.revenue)}</td><td>{d.bookings}</td></tr>
                ))}
                </tbody>
            </table>
        </figure>
    );
}