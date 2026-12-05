import { useCallback, useState } from 'react';
import { deleteHall, listHalls } from '../../api/adminHallsApi';
import ErrorBanner from '../../components/ErrorBanner';
import ConfirmDialog from '../../components/admin/ConfirmDialog';
import HallFormModal from '../../components/admin/HallFormModal';
import PageHeader from '../../components/admin/PageHeader';
import SeatLayoutPreview from '../../components/admin/SeatLayoutPreview';
import { useToast } from '../../components/admin/Toast';
import { useAdminList } from '../../hooks/useAdminList';

export default function HallsPage() {
    const { items: halls, loading, error, reload } = useAdminList(listHalls);
    const toast = useToast();

    const [editing, setEditing] = useState(undefined);   // undefined = closed, null = "add", object = "edit"
    const [deleting, setDeleting] = useState(null);
    const [deleteBusy, setDeleteBusy] = useState(false);
    const closeForm = useCallback(() => setEditing(undefined), []);

    function handleSaved(saved, wasEditing) {
        setEditing(undefined);
        toast.success(wasEditing ? `Saved “${saved.name}”` : `Created “${saved.name}” with ${saved.seatCount} seats`);
        reload();
    }

    async function confirmDelete() {
        setDeleteBusy(true);
        try {
            await deleteHall(deleting.id);
            toast.success(`Deleted “${deleting.name}”`);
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
            <PageHeader title="Halls & seats" subtitle="Rooms, their seat layouts, and premium rows."
                        actionLabel="Add hall" onAction={() => setEditing(null)} />

            {error && <div className="mb-4"><ErrorBanner title="Couldn't load halls" message={error.message} onRetry={reload} /></div>}

            {loading && <div className="grid gap-6 md:grid-cols-2"><div className="h-64 animate-pulse rounded-2xl bg-slate-900/60" /></div>}

            {halls?.length === 0 && (
                <p className="rounded-xl border border-dashed border-slate-700 p-8 text-center text-slate-400">
                    No halls yet. Click “Add hall” to create one.
                </p>
            )}

            <div className="grid gap-6 md:grid-cols-2 xl:grid-cols-3">
                {halls?.map((hall) => (
                    <article key={hall.id} className="flex flex-col rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
                        <div className="mb-4 flex items-start justify-between gap-3">
                            <div>
                                <h2 className="text-lg font-semibold">{hall.name}</h2>
                                <p className="text-sm text-slate-400">{hall.rows} × {hall.seatsPerRow} · {hall.seatCount} seats</p>
                            </div>
                            {hall.premiumRows.length > 0 && (
                                <span className="rounded-full bg-violet-500/20 px-2 py-0.5 text-xs font-medium text-violet-200">
                  Premium: {hall.premiumRows.join(', ')}
                </span>
                            )}
                        </div>

                        <div className="flex-1 rounded-xl bg-slate-950/60 p-4">
                            <SeatLayoutPreview rows={hall.rows} seatsPerRow={hall.seatsPerRow} premiumRows={hall.premiumRows} small />
                        </div>

                        <div className="mt-4 flex justify-end gap-2">
                            <button onClick={() => setEditing(hall)} aria-label={`Edit ${hall.name}`}
                                    className="rounded-lg px-3 py-1.5 text-sm text-slate-300 hover:bg-slate-800">Edit</button>
                            <button onClick={() => setDeleting(hall)} aria-label={`Delete ${hall.name}`}
                                    disabled={hall.hasShowtimes}
                                    title={hall.hasShowtimes ? 'This hall has showtimes' : undefined}
                                    className="rounded-lg px-3 py-1.5 text-sm text-rose-300 hover:bg-rose-500/10 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent">
                                Delete
                            </button>
                        </div>
                    </article>
                ))}
            </div>

            {editing !== undefined && <HallFormModal hall={editing} onClose={closeForm} onSaved={handleSaved} />}

            {deleting && (
                <ConfirmDialog
                    title="Delete hall?"
                    message={`“${deleting.name}” and its ${deleting.seatCount} seats will be permanently removed.`}
                    busy={deleteBusy}
                    onConfirm={confirmDelete}
                    onCancel={() => setDeleting(null)}
                />
            )}
        </section>
    );
}