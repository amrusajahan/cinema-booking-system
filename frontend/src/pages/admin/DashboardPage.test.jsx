import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { getDashboard } from '../../api/adminDashboardApi';
import { ApiError } from '../../api/httpClient';
import DashboardPage from './DashboardPage';

vi.mock('../../api/adminDashboardApi', () => ({ getDashboard: vi.fn() }));
vi.mock('../../auth/AuthContext', () => ({ useAuth: () => ({ user: { username: 'admin' } }) }));

const day = (date, revenue = 0) => ({ date, revenue, bookings: revenue ? 1 : 0, tickets: revenue ? 2 : 0 });

const makeDashboard = (overrides = {}) => ({
    generatedAt: '2030-01-01T10:00:00Z', zone: 'UTC', days: 14,
    summary: {
        revenueToday: 25, revenueInRange: 80, ticketsToday: 2, ticketsInRange: 6,
        bookingsInRange: 4, cancelledInRange: 1, upcomingShowtimes: 3, upcomingFillPercent: 12,
    },
    daily: [day('2029-12-31', 55), day('2030-01-01', 25)],
    upcoming: [{ id: 9, movieTitle: 'Midnight Bakery', hallName: 'Hall 1', startsAt: '2030-01-02T18:00:00Z', bookedSeats: 3, totalSeats: 30 }],
    topMovies: [{ movieId: 1, title: 'The Last Orbit', tickets: 6, revenue: 80 }],
    recentBookings: [{
        id: 12, status: 'CONFIRMED', customerName: 'Ana Perera', movieTitle: 'The Last Orbit',
        seats: [{}, {}], totalAmount: 25, createdAt: '2030-01-01T09:00:00Z',
    }],
    ...overrides,
});

function renderPage() {
    render(<MemoryRouter><DashboardPage /></MemoryRouter>);
}

describe('DashboardPage', () => {
    beforeEach(() => vi.resetAllMocks());

    it('shows the headline numbers and the lists', async () => {
        getDashboard.mockResolvedValue(makeDashboard());
        renderPage();

        expect(await screen.findByRole('group', { name: /revenue today/i })).toHaveTextContent('$25.00');
        expect(screen.getByRole('group', { name: /upcoming fill rate/i })).toHaveTextContent('12%');
        expect(screen.getByText('Ana Perera')).toBeInTheDocument();
        expect(screen.getByText('Midnight Bakery')).toBeInTheDocument();
    });

    it("asks for the browser's time zone and refetches when the range changes", async () => {
        const user = userEvent.setup();
        getDashboard.mockResolvedValue(makeDashboard());
        renderPage();
        await screen.findByRole('group', { name: /revenue today/i });

        expect(getDashboard).toHaveBeenCalledWith(
            { days: 14, zone: expect.any(String) }, expect.anything());

        await user.click(screen.getByRole('button', { name: '30 days' }));

        expect(getDashboard).toHaveBeenLastCalledWith(
            expect.objectContaining({ days: 30 }), expect.anything());
    });

    it('keeps showing the last good numbers when a refresh fails', async () => {
        const user = userEvent.setup();
        getDashboard
            .mockResolvedValueOnce(makeDashboard())
            .mockRejectedValue(new ApiError({ status: 0, code: 'NETWORK_ERROR', message: 'Cannot reach the server.' }));
        renderPage();
        await screen.findByRole('group', { name: /revenue today/i });

        await user.click(screen.getByRole('button', { name: /refresh/i }));

        expect(await screen.findByRole('alert')).toHaveTextContent(/cannot reach the server/i);
        expect(screen.getByRole('group', { name: /revenue today/i })).toHaveTextContent('$25.00');
    });

    it('shows friendly empty states for a theatre with no activity', async () => {
        getDashboard.mockResolvedValue(makeDashboard({
            summary: {
                revenueToday: 0, revenueInRange: 0, ticketsToday: 0, ticketsInRange: 0,
                bookingsInRange: 0, cancelledInRange: 0, upcomingShowtimes: 0, upcomingFillPercent: 0,
            },
            daily: [day('2030-01-01')], upcoming: [], topMovies: [], recentBookings: [],
        }));
        renderPage();

        expect(await screen.findByText(/no sales in this period yet/i)).toBeInTheDocument();
        expect(screen.getByText(/no shows in the next 7 days/i)).toBeInTheDocument();
        expect(screen.getByText(/no bookings yet/i)).toBeInTheDocument();
    });
});