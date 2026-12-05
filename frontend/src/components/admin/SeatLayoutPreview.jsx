import { rowLabels } from '../../utils/layout';

export default function SeatLayoutPreview({ rows, seatsPerRow, premiumRows = [], small = false }) {
    const premium = new Set(premiumRows);
    const cell = small ? 'h-2.5 w-2.5' : 'h-4 w-4';

    return (
        <div role="img" aria-label={`${rows} rows of ${seatsPerRow} seats`} className="space-y-1">
            <div className="mx-auto mb-2 h-1 w-3/4 rounded bg-amber-300/60" />
            {rowLabels(rows).map((label) => (
                <div key={label} className="flex justify-center gap-1">
                    {Array.from({ length: seatsPerRow }, (_, i) => (
                        <span key={i} className={`${cell} rounded-t-md rounded-b-sm ${premium.has(label) ? 'bg-violet-500' : 'bg-slate-600'}`} />
                    ))}
                </div>
            ))}
        </div>
    );
}