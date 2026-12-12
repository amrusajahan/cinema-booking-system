import { useCallback, useState } from 'react';
import { deleteMovie, listMovies } from '../../api/adminMoviesApi';
import ErrorBanner from '../../components/ErrorBanner';
import ConfirmDialog from '../../components/admin/ConfirmDialog';
import MovieFormModal from '../../components/admin/MovieFormModal';
import PageHeader from '../../components/admin/PageHeader';
import { useToast } from '../../components/admin/Toast';
import { useAdminList } from '../../hooks/useAdminList';
import Poster from "../../components/Poster.jsx";

export default function MoviesPage() {
    const { items: movies, loading, error, reload } = useAdminList(listMovies);
    const toast = useToast();

    const [editing, setEditing] = useState(undefined);   // undefined = closed, null = "add", object = "edit"
    const [deleting, setDeleting] = useState(null);
    const [deleteBusy, setDeleteBusy] = useState(false);

    const closeForm = useCallback(() => setEditing(undefined), []);

    function handleSaved(saved, wasEditing, posterError) {
        setEditing(undefined);
        if (posterError) {
            // The movie WAS saved; only the poster step failed.
            toast.error(`Saved “${saved.title}”, but the poster wasn't updated: ${posterError.message} Edit the movie to try again.`);
        } else {
            toast.success(wasEditing ? `Updated “${saved.title}”` : `Added “${saved.title}”`);
        }
        reload();
    }

    async function confirmDelete() {
        setDeleteBusy(true);
        try {
            await deleteMovie(deleting.id);
            toast.success(`Deleted “${deleting.title}”`);
            reload();
        } catch (err) {
            toast.error(err.message);   // e.g. the server's "has 6 showtimes. Remove them first."
        } finally {
            setDeleteBusy(false);
            setDeleting(null);
        }
    }

    return (
        <section>
            <PageHeader title="Movies" subtitle="The films you can schedule." actionLabel="Add movie" onAction={() => setEditing(null)} />

            {error && <div className="mb-4"><ErrorBanner title="Couldn't load movies" message={error.message} onRetry={reload} /></div>}

            <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/40">
                <table className="w-full min-w-[32rem] text-left text-sm">
                    <thead className="border-b border-slate-800 text-xs uppercase tracking-wide text-slate-500">
                    <tr>
                        <th className="px-4 py-3 font-medium">Title</th>
                        <th className="px-4 py-3 font-medium">Duration</th>
                        <th className="px-4 py-3 text-right font-medium">Actions</th>
                    </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-800">
                    {loading && [1, 2, 3].map((n) => (
                        <tr key={n} className="animate-pulse">
                            <td className="px-4 py-4"><div className="h-4 w-48 rounded bg-slate-800" /></td>
                            <td className="px-4 py-4"><div className="h-4 w-16 rounded bg-slate-800" /></td>
                            <td />
                        </tr>
                    ))}

                    {movies?.map((movie) => (
                        <tr key={movie.id} className="hover:bg-slate-800/30">
                            <td className="px-4 py-3">
                                <div className="flex items-center gap-3">
                                    <Poster url={movie.posterUrl} title={movie.title} seed={movie.id}
                                            className="h-16 w-11 shrink-0 rounded-md" />
                                    <div className="min-w-0">
                                        <p className="font-medium">{movie.title}</p>
                                        {movie.description && <p className="line-clamp-1 max-w-md text-xs text-slate-500">{movie.description}</p>}
                                    </div>
                                </div>
                            </td>
                            <td className="px-4 py-3 text-slate-400">{movie.durationMinutes} min</td>
                            <td className="px-4 py-3 text-right">
                                <button onClick={() => setEditing(movie)} aria-label={`Edit ${movie.title}`}
                                        className="rounded-lg px-3 py-1 text-slate-300 hover:bg-slate-800">Edit</button>
                                <button onClick={() => setDeleting(movie)} aria-label={`Delete ${movie.title}`}
                                        className="rounded-lg px-3 py-1 text-rose-300 hover:bg-rose-500/10">Delete</button>
                            </td>
                        </tr>
                    ))}

                    {movies?.length === 0 && (
                        <tr><td colSpan={3} className="px-4 py-10 text-center text-slate-400">
                            No movies yet. Click “Add movie” to create the first one.
                        </td></tr>
                    )}
                    </tbody>
                </table>
            </div>

            {editing !== undefined && <MovieFormModal movie={editing} onClose={closeForm} onSaved={handleSaved} />}

            {deleting && (
                <ConfirmDialog
                    title="Delete movie?"
                    message={`“${deleting.title}” will be permanently removed. This can't be undone.`}
                    busy={deleteBusy}
                    onConfirm={confirmDelete}
                    onCancel={() => setDeleting(null)}
                />
            )}
        </section>
    );
}