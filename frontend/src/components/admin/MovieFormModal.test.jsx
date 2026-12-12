import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createMovie, deletePoster, updateMovie, uploadPoster } from '../../api/adminMoviesApi';
import { ApiError } from '../../api/httpClient';
import MovieFormModal from './MovieFormModal';

vi.mock('../../api/adminMoviesApi', () => ({
    createMovie: vi.fn(), updateMovie: vi.fn(), uploadPoster: vi.fn(), deletePoster: vi.fn(),
}));

const png = () => new File(['x'], 'poster.png', { type: 'image/png' });

async function fillBasics(user) {
    await user.type(screen.getByLabelText(/title/i), 'Dune');
    await user.type(screen.getByLabelText(/duration/i), '155');
}

describe('MovieFormModal poster handling', () => {
    beforeEach(() => vi.resetAllMocks());

    it('creates the movie first, then uploads the chosen poster', async () => {
        const user = userEvent.setup();
        const onSaved = vi.fn();
        const withPoster = { id: 5, title: 'Dune', posterUrl: '/api/posters/x.png' };
        createMovie.mockResolvedValue({ id: 5, title: 'Dune', posterUrl: null });
        uploadPoster.mockResolvedValue(withPoster);

        render(<MovieFormModal movie={null} onClose={() => {}} onSaved={onSaved} />);
        await fillBasics(user);
        const file = png();
        await user.upload(screen.getByLabelText(/poster image/i), file);
        await user.click(screen.getByRole('button', { name: /save movie/i }));

        expect(uploadPoster).toHaveBeenCalledWith(5, file);
        expect(onSaved).toHaveBeenCalledWith(withPoster, false, null);
    });

    it('still reports the movie as saved when only the poster upload fails', async () => {
        const user = userEvent.setup();
        const onSaved = vi.fn();
        const saved = { id: 5, title: 'Dune', posterUrl: null };
        const failure = new ApiError({ status: 400, code: 'BAD_REQUEST', message: 'Only JPEG, PNG or WebP images are accepted.' });
        createMovie.mockResolvedValue(saved);
        uploadPoster.mockRejectedValue(failure);

        render(<MovieFormModal movie={null} onClose={() => {}} onSaved={onSaved} />);
        await fillBasics(user);
        await user.upload(screen.getByLabelText(/poster image/i), png());
        await user.click(screen.getByRole('button', { name: /save movie/i }));

        expect(onSaved).toHaveBeenCalledWith(saved, false, failure);
    });

    it('rejects a non-image file before anything is sent', async () => {
        const user = userEvent.setup({ applyAccept: false });   // let the test bypass the picker's accept filter
        render(<MovieFormModal movie={null} onClose={() => {}} onSaved={() => {}} />);

        await user.upload(screen.getByLabelText(/poster image/i), new File(['hi'], 'notes.txt', { type: 'text/plain' }));

        expect(screen.getByText(/use a jpeg, png or webp image/i)).toBeInTheDocument();
    });

    it('removes the current poster when asked', async () => {
        const user = userEvent.setup();
        const movie = { id: 5, title: 'Dune', description: null, durationMinutes: 155, posterUrl: '/api/posters/x.png' };
        updateMovie.mockResolvedValue(movie);
        deletePoster.mockResolvedValue({ ...movie, posterUrl: null });

        render(<MovieFormModal movie={movie} onClose={() => {}} onSaved={() => {}} />);
        await user.click(screen.getByRole('button', { name: /remove current poster/i }));
        await user.click(screen.getByRole('button', { name: /save movie/i }));

        expect(deletePoster).toHaveBeenCalledWith(5);
        expect(uploadPoster).not.toHaveBeenCalled();
    });
});