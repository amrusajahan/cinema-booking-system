import { useEffect, useState } from 'react';
import { createMovie, deletePoster, updateMovie, uploadPoster } from '../../api/adminMoviesApi';
import ErrorBanner from '../ErrorBanner';
import Poster from '../Poster';
import Spinner from '../Spinner';
import FormField from './FormField';
import Modal from './Modal';

const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const MAX_BYTES = 2 * 1024 * 1024;   // keep in sync with app.storage.max-poster-bytes

export default function MovieFormModal({ movie, onClose, onSaved }) {
    const editing = Boolean(movie);
    const [title, setTitle] = useState(movie?.title ?? '');
    const [description, setDescription] = useState(movie?.description ?? '');
    const [duration, setDuration] = useState(movie ? String(movie.durationMinutes) : '');
    const [file, setFile] = useState(null);
    const [fileError, setFileError] = useState(null);
    const [removePoster, setRemovePoster] = useState(false);
    const [preview, setPreview] = useState(null);
    const [touched, setTouched] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [serverError, setServerError] = useState(null);

    // A temporary blob: URL for the chosen file. Released when the file changes or the dialog closes.
    useEffect(() => {
        if (!file) { setPreview(null); return undefined; }
        const url = URL.createObjectURL(file);
        setPreview(url);
        return () => URL.revokeObjectURL(url);
    }, [file]);

    const minutes = Number(duration);
    const clientErrors = {};
    if (!title.trim()) clientErrors.title = 'Title is required';
    if (!Number.isInteger(minutes) || minutes < 1 || minutes > 600) {
        clientErrors.durationMinutes = 'Enter a whole number between 1 and 600';
    }
    const errors = { ...(serverError?.fieldErrors ?? {}), ...(touched ? clientErrors : {}) };
    const generalError = serverError && Object.keys(serverError.fieldErrors ?? {}).length === 0 ? serverError : null;

    function handleFile(event) {
        const chosen = event.target.files?.[0] ?? null;
        setFileError(null);
        if (!chosen) { setFile(null); return; }
        // Instant feedback only. The server re-checks the real bytes, so this is never the security boundary.
        if (!ALLOWED_TYPES.includes(chosen.type)) {
            setFile(null); setFileError('Use a JPEG, PNG or WebP image'); event.target.value = ''; return;
        }
        if (chosen.size > MAX_BYTES) {
            setFile(null); setFileError('Image must be 2 MB or smaller'); event.target.value = ''; return;
        }
        setFile(chosen);
        setRemovePoster(false);
    }

    async function handleSubmit(event) {
        event.preventDefault();
        setTouched(true);
        if (Object.keys(clientErrors).length > 0) return;

        setSubmitting(true);
        setServerError(null);
        const payload = { title: title.trim(), description: description.trim() || null, durationMinutes: minutes };
        try {
            const saved = editing ? await updateMovie(movie.id, payload) : await createMovie(payload);

            // The movie is saved now. A poster problem must not lose it, so it's reported separately.
            let result = saved;
            let posterError = null;
            try {
                if (file) result = await uploadPoster(saved.id, file);
                else if (removePoster && movie?.posterUrl) result = await deletePoster(saved.id);
            } catch (err) {
                posterError = err;
            }
            onSaved(result, editing, posterError);
        } catch (err) {
            setServerError(err);
        } finally {
            setSubmitting(false);
        }
    }

    const showExisting = editing && movie.posterUrl && !removePoster && !file;

    return (
        <Modal title={editing ? 'Edit movie' : 'Add movie'} onClose={onClose}>
            <form onSubmit={handleSubmit} noValidate className="space-y-4">
                {generalError && <ErrorBanner message={generalError.message} />}

                <FormField id="movie-title" label="Title" value={title} maxLength={200}
                           onChange={(e) => setTitle(e.target.value)} error={errors.title} />
                <FormField id="movie-duration" label="Duration (minutes)" type="number" inputMode="numeric" min="1" max="600"
                           value={duration} onChange={(e) => setDuration(e.target.value)} error={errors.durationMinutes} />
                <FormField id="movie-description" label="Description" multiline rows={3} maxLength={2000}
                           hint="Optional" value={description} onChange={(e) => setDescription(e.target.value)}
                           error={errors.description} />

                <div className="flex gap-4">
                    <div className="w-24 shrink-0">
                        {preview ? (
                            <img src={preview} alt="Selected poster preview" className="aspect-[2/3] w-full rounded-lg object-cover" />
                        ) : showExisting ? (
                            <Poster url={movie.posterUrl} title={movie.title} seed={movie.id} className="aspect-[2/3] w-full rounded-lg" />
                        ) : (
                            <div className="flex aspect-[2/3] w-full items-center justify-center rounded-lg border border-dashed border-slate-700 p-2 text-center text-xs text-slate-500">
                                No poster
                            </div>
                        )}
                    </div>

                    <div className="min-w-0 flex-1 space-y-2">
                        <label htmlFor="movie-poster" className="block text-sm font-medium text-slate-300">Poster image</label>
                        <input id="movie-poster" type="file" accept="image/jpeg,image/png,image/webp" onChange={handleFile}
                               className="block w-full text-sm text-slate-400 file:mr-3 file:cursor-pointer file:rounded-lg file:border-0 file:bg-slate-800 file:px-3 file:py-2 file:text-sm file:font-medium file:text-slate-200 hover:file:bg-slate-700" />
                        {fileError
                            ? <p className="text-xs text-rose-400">{fileError}</p>
                            : <p className="text-xs text-slate-500">JPEG, PNG or WebP, up to 2 MB. Portrait (2:3) looks best.</p>}

                        {editing && movie.posterUrl && !file && (
                            <button type="button" onClick={() => setRemovePoster((v) => !v)}
                                    className="text-xs text-rose-300 hover:underline">
                                {removePoster ? 'Keep current poster' : 'Remove current poster'}
                            </button>
                        )}
                    </div>
                </div>

                <div className="flex justify-end gap-3 pt-2">
                    <button type="button" onClick={onClose}
                            className="rounded-xl bg-slate-800 px-4 py-2 text-sm font-medium hover:bg-slate-700">Cancel</button>
                    <button type="submit" disabled={submitting}
                            className="flex items-center gap-2 rounded-xl bg-amber-400 px-4 py-2 text-sm font-semibold text-slate-900 hover:bg-amber-300 disabled:opacity-60">
                        {submitting && <Spinner className="h-4 w-4" />} Save movie
                    </button>
                </div>
            </form>
        </Modal>
    );
}