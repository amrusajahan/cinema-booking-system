export default function OccupancyBar({ booked, total }) {
    const pct = total ? Math.round((booked / total) * 100) : 0;
    return (
        <div>
            <div className="mb-1 flex justify-between text-xs text-slate-400">
                <span>{booked} / {total} seats</span><span>{pct}%</span>
            </div>
            <div className="h-1.5 overflow-hidden rounded-full bg-slate-800"
                 role="progressbar" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100} aria-label="Seats booked">
                <div className="h-full rounded-full bg-amber-400" style={{ width: `${pct}%` }} />
            </div>
        </div>
    );
}