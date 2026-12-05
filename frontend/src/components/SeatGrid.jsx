import Seat from './Seat';

function LegendItem({ className, label }) {
    return (
        <div className="flex items-center gap-2 text-xs text-slate-400">
            <span className={`h-4 w-4 rounded-t-md rounded-b-sm border ${className}`} />
            {label}
        </div>
    );
}

export default function SeatGrid({ seats, selectedIds, highlightedIds, onToggle }) {
    // Group the flat seat list into rows, preserving the backend's order (A1..A6, B1..B6, ...).
    const rows = new Map();
    for (const seat of seats) {
        if (!rows.has(seat.rowLabel)) rows.set(seat.rowLabel, []);
        rows.get(seat.rowLabel).push(seat);
    }

    return (
        <div className="space-y-8">
            {/* The screen */}
            <div className="mx-auto w-4/5">
                <div className="h-3 rounded-t-[100%] bg-linear-to-b from-amber-200/80 to-transparent shadow-[0_20px_60px_10px_rgba(251,191,36,0.25)]" />
                <p className="mt-2 text-center text-xs uppercase tracking-[0.4em] text-slate-500">Screen</p>
            </div>

            {/* The seats */}
            <div className="overflow-x-auto">
                <div className="mx-auto flex w-fit flex-col gap-3">
                    {[...rows.entries()].map(([rowLabel, rowSeats]) => (
                        <div key={rowLabel} className="flex items-center gap-3">
                            <span className="w-5 text-center text-sm font-semibold text-slate-500">{rowLabel}</span>
                            <div className="flex gap-2">
                                {rowSeats.map((seat, index) => (
                                    <div
                                        key={seat.id}
                                        // a walkway in the middle of wide rows
                                        className={rowSeats.length > 4 && index === Math.ceil(rowSeats.length / 2) - 1 ? 'mr-5' : ''}
                                    >
                                        <Seat
                                            seat={seat}
                                            selected={selectedIds.has(seat.id)}
                                            highlighted={highlightedIds.has(seat.id)}
                                            onToggle={onToggle}
                                        />
                                    </div>
                                ))}
                            </div>
                            <span className="w-5 text-center text-sm font-semibold text-slate-500">{rowLabel}</span>
                        </div>
                    ))}
                </div>
            </div>

            {/* Legend */}
            <div className="flex flex-wrap justify-center gap-x-6 gap-y-2">
                <LegendItem className="border-slate-500 bg-slate-600" label="Available" />
                <LegendItem className="border-amber-300 bg-amber-400" label="Selected" />
                <LegendItem className="border-slate-800 bg-slate-800" label="Taken" />
                {seats.some((s) => s.type === 'PREMIUM') && (
                    <LegendItem className="border-violet-400 bg-violet-600" label="Premium" />
                )}
            </div>
        </div>
    );
}