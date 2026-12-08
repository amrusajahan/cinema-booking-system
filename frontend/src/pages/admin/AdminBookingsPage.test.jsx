import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { cancelBooking, listBookings } from '../../api/adminBookingsApi';
import { ToastProvider } from '../../components/admin/Toast';
import AdminBookingsPage from './AdminBookingsPage';

vi.mock('../../api/adminBookingsApi', () => ({ listBookings: vi.fn(), cancelBooking: vi.fn() }));

const line = (n, released = false) => ({ seatId: n, rowLabel: 'A', seatNumber: n, type: 'STANDARD', price: 12.5, released });
const booking = (overrides = {}) => ({
    id: 12, status: 'CONFIRMED', customerName: 'Ana Perera', customerEmail: 'ana@example.com',
    totalAmount: 25, createdAt: '2030-01-01T08:00:00Z', cancelledAt: null,
    showtimeId: 5, movieTitle: 'The Last Orbit', hallName: 'Hall 1', showtimeStartsAt: '2030-01-02T18:00:00Z',
    cancellable: true, seats: [line(1), line(2)], ...overrides,
});
const pageOf = (items, extra = {}) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: 1, ...extra });

function renderPage(url = '/admin/bookings') {
    render(
        <MemoryRouter initialEntries={[url]}>
            <ToastProvider><AdminBookingsPage /></ToastProvider>
        </MemoryRouter>,
    );
}

describe('AdminBookingsPage', () => {
    beforeEach(() => vi.resetAllMocks());

    it('lists bookings with their seat labels', async () => {
        listBookings.mockResolvedValue(pageOf([booking()]));
        renderPage();

        const customerCell = await screen.findByText('Ana Perera');
        const row = customerCell.closest('tr');

        expect(within(row).getByText('A1, A2')).toBeInTheDocument();
        expect(within(row).getByText('Confirmed')).toBeInTheDocument();
    });

    it('starts from the filters in the URL', async () => {
        listBookings.mockResolvedValue(pageOf([]));
        renderPage('/admin/bookings?status=CANCELLED&q=ana&page=2');

        await screen.findByText(/no bookings match these filters/i);
        expect(listBookings).toHaveBeenCalledWith(
            expect.objectContaining({ status: 'CANCELLED', q: 'ana', page: 2 }), expect.anything());
    });

    it('re-queries from page 0 when a filter changes', async () => {
        const user = userEvent.setup();
        listBookings.mockResolvedValue(pageOf([booking()]));
        renderPage('/admin/bookings?page=1');
        await screen.findByText('Ana Perera');

        await user.selectOptions(screen.getByLabelText('Status'), 'CANCELLED');

        await waitFor(() => expect(listBookings).toHaveBeenLastCalledWith(
            expect.objectContaining({ status: 'CANCELLED', page: 0 }), expect.anything()));
    });

    it('requests the next page', async () => {
        const user = userEvent.setup();
        listBookings.mockResolvedValue(pageOf([booking()], { totalItems: 45, totalPages: 3 }));
        renderPage();
        await screen.findByText('Ana Perera');

        await user.click(screen.getByRole('button', { name: /next/i }));

        await waitFor(() => expect(listBookings).toHaveBeenLastCalledWith(
            expect.objectContaining({ page: 1 }), expect.anything()));
    });

    it('cancels a booking after an explicit confirmation', async () => {
        const user = userEvent.setup();
        listBookings.mockResolvedValue(pageOf([booking()]));
        cancelBooking.mockResolvedValue(booking({
            status: 'CANCELLED', cancellable: false, cancelledAt: '2030-01-01T09:00:00Z', seats: [line(1, true), line(2, true)],
        }));
        renderPage();

        await user.click(await screen.findByRole('button', { name: /open booking 12/i }));
        await user.click(screen.getByRole('button', { name: /^cancel booking$/i }));
        expect(cancelBooking).not.toHaveBeenCalled();                    // nothing happens until confirmed
        await user.click(screen.getByRole('button', { name: /yes, cancel booking/i }));

        expect(cancelBooking).toHaveBeenCalledWith(12);
        expect(await screen.findByRole('status')).toHaveTextContent(/booking #12 cancelled/i);
        expect(screen.getByText(/the seats were released/i)).toBeInTheDocument();
    });

    it('offers no cancel button when the server says the booking is not cancellable', async () => {
        const user = userEvent.setup();
        listBookings.mockResolvedValue(pageOf([booking({ cancellable: false })]));
        renderPage();

        await user.click(await screen.findByRole('button', { name: /open booking 12/i }));

        expect(screen.queryByRole('button', { name: /cancel booking/i })).not.toBeInTheDocument();
        expect(screen.getByText(/already started/i)).toBeInTheDocument();
    });
});