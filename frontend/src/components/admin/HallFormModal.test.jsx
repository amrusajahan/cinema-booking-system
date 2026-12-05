import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { updateHall } from '../../api/adminHallsApi';
import HallFormModal from './HallFormModal';

vi.mock('../../api/adminHallsApi', () => ({ createHall: vi.fn(), updateHall: vi.fn() }));

const hall = { id: 1, name: 'Hall 1', rows: 5, seatsPerRow: 6, seatCount: 30, premiumRows: [], hasShowtimes: true };

describe('HallFormModal', () => {
    beforeEach(() => vi.resetAllMocks());

    it('locks the size inputs when the hall already has showtimes', () => {
        render(<HallFormModal hall={hall} onClose={() => {}} onSaved={() => {}} />);

        expect(screen.getByLabelText('Rows')).toBeDisabled();
        expect(screen.getByLabelText('Seats per row')).toBeDisabled();
        expect(screen.getByLabelText('Hall name')).toBeEnabled();
    });

    it('submits the chosen premium rows', async () => {
        const user = userEvent.setup();
        updateHall.mockResolvedValue({ ...hall, premiumRows: ['E'] });

        render(<HallFormModal hall={hall} onClose={() => {}} onSaved={() => {}} />);
        await user.click(screen.getByLabelText('Row E'));
        await user.click(screen.getByRole('button', { name: /save hall/i }));

        expect(updateHall).toHaveBeenCalledWith(1, { name: 'Hall 1', rows: 5, seatsPerRow: 6, premiumRows: ['E'] });
    });
});