import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { useShowtimes } from '../hooks/useShowtimes';
import ShowtimesPage from './ShowtimesPage';

vi.mock('../hooks/useShowtimes', () => ({ useShowtimes: vi.fn() }));

const showtimes = [
    { id: 1, movieId: 7, movieTitle: 'The Last Orbit', posterUrl: '', durationMinutes: 120, hallName: 'Hall 1', startsAt: '2030-01-01T14:00:00Z', basePrice: 12.5 },
    { id: 2, movieId: 7, movieTitle: 'The Last Orbit', posterUrl: '', durationMinutes: 120, hallName: 'Hall 1', startsAt: '2030-01-01T18:00:00Z', basePrice: 15 },
    { id: 3, movieId: 7, movieTitle: 'The Last Orbit', posterUrl: '', durationMinutes: 120, hallName: 'Hall 1', startsAt: '2030-01-03T14:00:00Z', basePrice: 12.5 },
];

function renderPage() {
    render(
        <MemoryRouter>
            <ShowtimesPage />
        </MemoryRouter>,
    );
}

describe('ShowtimesPage', () => {
    beforeEach(() => {
        vi.resetAllMocks();
        useShowtimes.mockReturnValue({ showtimes, loading: false, error: null, retry: vi.fn() });
    });

    it('progressively reveals dates, matching times, and the booking link', async () => {
        const user = userEvent.setup();
        renderPage();

        const dateSelect = screen.getByRole('combobox', { name: 'Select Date' });
        expect(dateSelect.options).toHaveLength(3);
        expect(screen.queryByRole('combobox', { name: 'Select Time' })).not.toBeInTheDocument();
        expect(screen.queryByRole('link', { name: 'Book Ticket' })).not.toBeInTheDocument();

        const firstDate = dateSelect.options[1].value;
        const secondDate = dateSelect.options[2].value;
        await user.selectOptions(dateSelect, firstDate);

        const timeSelect = screen.getByRole('combobox', { name: 'Select Time' });
        expect(timeSelect.options).toHaveLength(3);
        await user.selectOptions(timeSelect, '2');
        expect(screen.getByRole('link', { name: 'Book Ticket' })).toHaveAttribute('href', '/showtimes/2');

        await user.selectOptions(dateSelect, secondDate);
        expect(screen.queryByRole('link', { name: 'Book Ticket' })).not.toBeInTheDocument();
        expect(screen.getByRole('combobox', { name: 'Select Time' }).value).toBe('');
        expect(within(screen.getByRole('combobox', { name: 'Select Time' })).getAllByRole('option')).toHaveLength(2);
    });
});
