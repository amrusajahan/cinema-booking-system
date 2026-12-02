import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/httpClient';
import { createBooking } from '../api/bookingsApi';
import { getSeatMap } from '../api/showtimesApi';
import SeatSelectionPage from './SeatSelectionPage';

// Replace the network layer. Everything else (hooks, components) is real.
vi.mock('../api/showtimesApi', () => ({ getSeatMap: vi.fn() }));
vi.mock('../api/bookingsApi', () => ({ createBooking: vi.fn() }));

const makeMap = (bookedIds = []) => ({
    showtimeId: 1,
    movieTitle: 'The Last Orbit',
    hallName: 'Hall 1',
    startsAt: '2030-01-01T18:00:00Z',
    seats: [1, 2, 3].map((n) => ({
        id: n, rowLabel: 'A', seatNumber: n, type: 'STANDARD', price: 12.5, booked: bookedIds.includes(n),
    })),
});

function renderPage() {
    render(
        <MemoryRouter initialEntries={['/showtimes/1']}>
            <Routes>
                <Route path="/showtimes/:showtimeId" element={<SeatSelectionPage />} />
            </Routes>
        </MemoryRouter>,
    );
}

async function pickSeatAndFillForm(user, seatName = /seat a1, available/i) {
    await user.click(await screen.findByRole('button', { name: seatName }));
    await user.type(screen.getByLabelText(/full name/i), 'Ana');
    await user.type(screen.getByLabelText(/email/i), 'ana@example.com');
}

describe('SeatSelectionPage', () => {
    beforeEach(() => vi.resetAllMocks());

    it('shows the "someone beat you to it" banner when the server answers 409', async () => {
        const user = userEvent.setup();
        getSeatMap
            .mockResolvedValueOnce(makeMap())          // initial load: A1 looks free
            .mockResolvedValue(makeMap([1]));          // after the conflict: A1 is taken
        createBooking.mockRejectedValue(
            new ApiError({ status: 409, code: 'SEAT_UNAVAILABLE', message: 'Taken', seatIds: [1] }),
        );

        renderPage();
        await pickSeatAndFillForm(user);
        await user.click(screen.getByRole('button', { name: /confirm booking/i }));

        expect(await screen.findByText(/someone beat you to it/i)).toBeInTheDocument();
        expect(screen.getByRole('button', { name: /seat a1, booked/i })).toBeDisabled();
    });

    it('shows the confirmation card after a successful booking', async () => {
        const user = userEvent.setup();
        getSeatMap.mockResolvedValue(makeMap());
        createBooking.mockResolvedValue({
            id: 7, customerEmail: 'ana@example.com', totalAmount: 12.5,
            seats: [{ seatId: 1, rowLabel: 'A', seatNumber: 1, price: 12.5 }],
        });

        renderPage();
        await pickSeatAndFillForm(user);
        await user.click(screen.getByRole('button', { name: /confirm booking/i }));

        expect(await screen.findByText(/all set/i)).toBeInTheDocument();
        expect(createBooking).toHaveBeenCalledWith(
            expect.objectContaining({ showtimeId: 1, seatIds: [1], customerName: 'Ana' }),
        );
    });

    it('blocks submission and shows inline errors when the form is empty', async () => {
        const user = userEvent.setup();
        getSeatMap.mockResolvedValue(makeMap());

        renderPage();
        await user.click(await screen.findByRole('button', { name: /seat a1, available/i }));
        await user.click(screen.getByRole('button', { name: /confirm booking/i }));

        expect(screen.getByText(/please enter your name/i)).toBeInTheDocument();
        expect(createBooking).not.toHaveBeenCalled();
    });
});