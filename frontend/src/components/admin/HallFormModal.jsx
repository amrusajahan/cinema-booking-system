import { useState } from 'react';
import { createHall, updateHall } from '../../api/adminHallsApi';
import { rowLabels } from '../../utils/layout';
import ErrorBanner from '../ErrorBanner';
import Spinner from '../Spinner';
import FormField from './FormField';
import Modal from './Modal';
import SeatLayoutPreview from './SeatLayoutPreview';

const isInt = (n, min, max) => Number.isInteger(n) && n >= min && n <= max;

export default function HallFormModal({ hall, onClose, onSaved }) {
    const editing = Boolean(hall);
    const layoutLocked = Boolean(hall?.hasShowtimes);

    const [name, setName] = useState(hall?.name ?? '');
    const [rows, setRows] = useState(String(hall?.rows ?? 5));
    const [seatsPerRow, setSeatsPerRow] = useState(String(hall?.seatsPerRow ?? 6));
    const [premium, setPremium] = useState(() => new Set(hall?.premiumRows ?? []));
    const [touched, setTouched] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [serverError, setServerError] = useState(null);

    // ---- derived: nothing here is stored separately ----
    const rowsN = Number(rows);
    const perRowN = Number(seatsPerRow);
    const layoutValid = isInt(rowsN, 1, 26) && isInt(perRowN, 1, 20);
    const labels = layoutValid ? rowLabels(rowsN) : [];
    const premiumRows = labels.filter((l) => premium.has(l));   // drops premium rows that no longer exist

    const clientErrors = {};
    if (!name.trim()) clientErrors.name = 'Name is required';
    if (!isInt(rowsN, 1, 26)) clientErrors.rows = 'Whole number from 1 to 26';
    if (!isInt(perRowN, 1, 20)) clientErrors.seatsPerRow = 'Whole number from 1 to 20';
    const errors = { ...(serverError?.fieldErrors ?? {}), ...(touched ? clientErrors : {}) };
    const generalError = serverError && Object.keys(serverError.fieldErrors ?? {}).length === 0 ? serverError : null;

    function togglePremium(label) {
        setPremium((prev) => {
            const next = new Set(prev);
            next.has(label) ? next.delete(label) : next.add(label);
            return next;
        });
    }

    async function handleSubmit(event) {
        event.preventDefault();
        setTouched(true);
        if (Object.keys(clientErrors).length > 0) return;

        setSubmitting(true);
        setServerError(null);
        const payload = { name: name.trim(), rows: rowsN, seatsPerRow: perRowN, premiumRows };
        try {
            const saved = editing ? await updateHall(hall.id, payload) : await createHall(payload);
            onSaved(saved, editing);
        } catch (err) {
            setServerError(err);
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <Modal title={editing ? `Edit ${hall.name}` : 'Add hall'} onClose={onClose} wide>
            <form onSubmit={handleSubmit} noValidate className="space-y-5">
                {generalError && <ErrorBanner message={generalError.message} />}
                {layoutLocked && (
                    <p className="rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-sm text-amber-200">
                        This hall has showtimes, so its size is locked. You can still rename it and change premium rows.
                    </p>
                )}

                <FormField id="hall-name" label="Hall name" value={name} maxLength={100}
                           onChange={(e) => setName(e.target.value)} error={errors.name} />

                <div className="grid grid-cols-2 gap-4">
                    <FormField id="hall-rows" label="Rows" type="number" inputMode="numeric" min="1" max="26"
                               value={rows} disabled={layoutLocked} onChange={(e) => setRows(e.target.value)}
                               error={errors.rows} hint="Labelled A, B, C…" />
                    <FormField id="hall-per-row" label="Seats per row" type="number" inputMode="numeric" min="1" max="20"
                               value={seatsPerRow} disabled={layoutLocked} onChange={(e) => setSeatsPerRow(e.target.value)}
                               error={errors.seatsPerRow} />
                </div>

                <fieldset>
                    <legend className="mb-2 text-sm font-medium text-slate-300">Premium rows</legend>
                    {labels.length === 0 ? (
                        <p className="text-xs text-slate-500">Enter a valid number of rows first.</p>
                    ) : (
                        <div className="flex flex-wrap gap-2">
                            {labels.map((label) => (
                                <label key={label}
                                       className={`cursor-pointer select-none rounded-full border px-3 py-1 text-sm transition has-focus-visible:ring-2 has-focus-visible:ring-amber-300 ${
                                           premium.has(label) ? 'border-violet-400 bg-violet-500/20 text-violet-200' : 'border-slate-700 text-slate-400 hover:border-slate-500'
                                       }`}>
                                    <input type="checkbox" className="sr-only" checked={premium.has(label)} onChange={() => togglePremium(label)} />
                                    Row {label}
                                </label>
                            ))}
                        </div>
                    )}
                </fieldset>

                {layoutValid && (
                    <div className="rounded-xl border border-slate-800 bg-slate-950/60 p-4">
                        <SeatLayoutPreview rows={rowsN} seatsPerRow={perRowN} premiumRows={premiumRows} />
                        <p className="mt-3 text-center text-xs text-slate-500">
                            {rowsN * perRowN} seats · {premiumRows.length} premium {premiumRows.length === 1 ? 'row' : 'rows'}
                        </p>
                    </div>
                )}

                <div className="flex justify-end gap-3">
                    <button type="button" onClick={onClose}
                            className="rounded-xl bg-slate-800 px-4 py-2 text-sm font-medium hover:bg-slate-700">Cancel</button>
                    <button type="submit" disabled={submitting}
                            className="flex items-center gap-2 rounded-xl bg-amber-400 px-4 py-2 text-sm font-semibold text-slate-900 hover:bg-amber-300 disabled:opacity-60">
                        {submitting && <Spinner className="h-4 w-4" />} Save hall
                    </button>
                </div>
            </form>
        </Modal>
    );
}