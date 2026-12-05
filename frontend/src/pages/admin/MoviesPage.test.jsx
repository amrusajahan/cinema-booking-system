import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createMovie, deleteMovie, listMovies } from '../../api/adminMoviesApi';
import { ApiError } from '../../api/httpClient';
import { ToastProvider } from '../../components/admin/Toast';
import MoviesPage from './MoviesPage';

vi.mock('../../api/adminMoviesApi', () => ({
    listMovies: vi.fn(), createMovie: vi.fn(), updateMovie: vi.fn(), deleteMovie: vi.fn(),
}));

const orbit = { id: 1, title: 'The Last Orbit', description: 'Space.', durationMinutes: 128 };

function renderPage() {
    render(<ToastProvider><MoviesPage /></ToastProvider>);
}

describe('MoviesPage', () => {
    beforeEach(() => vi.resetAllMocks());

    it('lists the movies from the API', async () => {
        listMovies.mockResolvedValue([orbit]);
        renderPage();
        expect(await screen.findByText('The Last Orbit')).toBeInTheDocument();
        expect(screen.getByText('128 min')).toBeInTheDocument();
    });

    it('shows an empty state when there are no movies', async () => {
        listMovies.mockResolvedValue([]);
        renderPage();
        expect(await screen.findByText(/no movies yet/i)).toBeInTheDocument();
    });

    it('creates a movie, sending the duration as a number, then refreshes the list', async () => {
        const user = userEvent.setup();
        const dune = { id: 2, title: 'Dune', description: null, durationMinutes: 155 };
        listMovies.mockResolvedValueOnce([orbit]).mockResolvedValue([orbit, dune]);
        createMovie.mockResolvedValue(dune);

        renderPage();
        await user.click(await screen.findByRole('button', { name: /add movie/i }));
        await user.type(screen.getByLabelText(/title/i), 'Dune');
        await user.type(screen.getByLabelText(/duration/i), '155');
        await user.click(screen.getByRole('button', { name: /save movie/i }));

        expect(createMovie).toHaveBeenCalledWith({ title: 'Dune', description: null, durationMinutes: 155 });
        expect(await screen.findByText('Dune')).toBeInTheDocument();
    });

    it('blocks submission and shows inline errors for an empty form', async () => {
        const user = userEvent.setup();
        listMovies.mockResolvedValue([]);

        renderPage();
        await user.click(await screen.findByRole('button', { name: /add movie/i }));
        await user.click(screen.getByRole('button', { name: /save movie/i }));

        expect(screen.getByText(/title is required/i)).toBeInTheDocument();
        expect(createMovie).not.toHaveBeenCalled();
    });

    it("shows the server's message when deleting a movie that is in use", async () => {
        const user = userEvent.setup();
        listMovies.mockResolvedValue([orbit]);
        deleteMovie.mockRejectedValue(
            new ApiError({ status: 409, code: 'MOVIE_IN_USE', message: '“The Last Orbit” has 3 showtimes. Remove them first.' }),
        );

        renderPage();
        await user.click(await screen.findByRole('button', { name: /delete the last orbit/i }));
        await user.click(screen.getByRole('button', { name: /^delete$/i }));   // the dialog's confirm button

        expect(await screen.findByRole('alert')).toHaveTextContent(/has 3 showtimes/i);
    });
});