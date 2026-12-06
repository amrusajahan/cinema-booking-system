import { fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createShowtime } from '../../api/adminShowtimesApi';
import { ApiError } from '../../api/httpClient';
import ShowtimeFormModal from './ShowtimeFormModal';

vi.mock('../../api/adminShowtimesApi', () => ({ createShowtime: vi.fn(), updateShowtime: vi.fn() }));

const movies = [{ id: 1, title: 'The Last Orbit', durationMinutes: 128 }];
const halls = [{ id: 7, name: 'Hall 1', seatCount: 30 }];

async function fillForm(user, startValue = '2030-01-01T18:30') {
    await user.selectOptions(screen.getByLabelText('Movie'), '1');
    fireEvent.change(screen.getByLabelText('Starts'), { target: { value: startValue } });   // datetime-local + user-event is flaky
}

describe('ShowtimeFormModal', () => {
    beforeEach(() => vi.resetAllMocks());

    it('sends the local wall-clock time as a UTC instant, with numeric ids and price', async () => {
        const user = userEvent.setup();
        createShowtime.mockResolvedValue({ id: 1, movieTitle: 'The Last Orbit', startsAt: '2030-01-01T13:00:00.000Z' });

        render(<ShowtimeFormModal showtime={null} movies={movies} halls={halls} onClose={() => {}} onSaved={() => {}} />);
        await fillForm(user);
        await user.click(screen.getByRole('button', { name: /save showtime/i }));

        expect(createShowtime).toHaveBeenCalledWith({
            movieId: 1,
            hallId: 7,                                                  // the only hall is preselected
            startsAt: new Date('2030-01-01T18:30').toISOString(),       // same conversion, any timezone
            basePrice: 12.5,
        });
    });

    it('refuses a start time in the past without calling the API', async () => {
        const user = userEvent.setup();
        render(<ShowtimeFormModal showtime={null} movies={movies} halls={halls} onClose={() => {}} onSaved={() => {}} />);

        await fillForm(user, '2001-01-01T10:00');
        await user.click(screen.getByRole('button', { name: /save showtime/i }));

        expect(screen.getByText(/must be in the future/i)).toBeInTheDocument();
        expect(createShowtime).not.toHaveBeenCalled();
    });

    it('shows the overlap message from the server inside the dialog', async () => {
        const user = userEvent.setup();
        createShowtime.mockRejectedValue(new ApiError({
            status: 409, code: 'SHOWTIME_OVERLAP', message: '“The Last Orbit” already occupies Hall 1 at that time.',
        }));

        render(<ShowtimeFormModal showtime={null} movies={movies} halls={halls} onClose={() => {}} onSaved={() => {}} />);
        await fillForm(user);
        await user.click(screen.getByRole('button', { name: /save showtime/i }));

        expect(await screen.findByRole('alert')).toHaveTextContent(/already occupies hall 1/i);
    });

    it('freezes movie, hall and time once seats are booked, leaving only the price editable', () => {
        const showtime = { id: 5, movieId: 1, hallId: 7, startsAt: '2030-01-01T13:00:00.000Z', basePrice: 12.5, bookedSeats: 3 };
        render(<ShowtimeFormModal showtime={showtime} movies={movies} halls={halls} onClose={() => {}} onSaved={() => {}} />);

        expect(screen.getByLabelText('Movie')).toBeDisabled();
        expect(screen.getByLabelText('Hall')).toBeDisabled();
        expect(screen.getByLabelText('Starts')).toBeDisabled();
        expect(screen.getByLabelText(/base price/i)).toBeEnabled();
    });
});