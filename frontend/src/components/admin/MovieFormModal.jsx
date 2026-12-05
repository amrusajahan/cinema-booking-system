import { useState } from 'react';
import { createMovie, updateMovie } from '../../api/adminMoviesApi';
import ErrorBanner from '../ErrorBanner';
import Spinner from '../Spinner';
import FormField from './FormField';
import Modal from './Modal';

export default function MovieFormModal({ movie, onClose, onSaved }) {
    const editing = Boolean(movie);
    const [title, setTitle] = useState(movie?.title ?? '');
    const [description, setDescription] = useState(movie?.description ?? '');
    const [duration, setDuration] = useState(movie ? String(movie.durationMinutes) : '');
    const [touched, setTouched] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [serverError, setServerError] = useState(null);

    // Derived validation (mirrors the server's rules for instant feedback; the server stays the authority)
    const minutes = Number(duration);
    const clientErrors = {};
    if (!title.trim()) clientErrors.title = 'Title is required';
    if (!Number.isInteger(minutes) || minutes < 1 || minutes > 600) {
        clientErrors.durationMinutes = 'Enter a whole number between 1 and 600';
    }
    const errors = { ...(serverError?.fieldErrors ?? {}), ...(touched ? clientErrors : {}) };
    const generalError = serverError && Object.keys(serverError.fieldErrors ?? {}).length === 0 ? serverError : null;

    async function handleSubmit(event) {
        event.preventDefault();
        setTouched(true);
        if (Object.keys(clientErrors).length > 0) return;

        setSubmitting(true);
        setServerError(null);
        const payload = { title: title.trim(), description: description.trim() || null, durationMinutes: minutes };
        try {
            const saved = editing ? await updateMovie(movie.id, payload) : await createMovie(payload);
            onSaved(saved, editing);
        } catch (err) {
            setServerError(err);
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <Modal title={editing ? 'Edit movie' : 'Add movie'} onClose={onClose}>
            <form onSubmit={handleSubmit} noValidate className="space-y-4">
                {generalError && <ErrorBanner message={generalError.message} />}
                <FormField id="movie-title" label="Title" value={title} maxLength={200}
                           onChange={(e) => setTitle(e.target.value)} error={errors.title} />
                <FormField id="movie-duration" label="Duration (minutes)" type="number" inputMode="numeric" min="1" max="600"
                           value={duration} onChange={(e) => setDuration(e.target.value)} error={errors.durationMinutes} />
                <FormField id="movie-description" label="Description" multiline rows={4} maxLength={2000}
                           hint="Optional" value={description} onChange={(e) => setDescription(e.target.value)}
                           error={errors.description} />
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