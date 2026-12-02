import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import SeatGrid from './SeatGrid';

const seats = [
    { id: 1, rowLabel: 'A', seatNumber: 1, type: 'STANDARD', price: 12.5, booked: false },
    { id: 2, rowLabel: 'A', seatNumber: 2, type: 'STANDARD', price: 12.5, booked: true },
    { id: 3, rowLabel: 'B', seatNumber: 1, type: 'STANDARD', price: 12.5, booked: false },
];

function renderGrid(props = {}) {
    const onToggle = vi.fn();
    render(<SeatGrid seats={seats} selectedIds={new Set()} highlightedIds={new Set()} onToggle={onToggle} {...props} />);
    return onToggle;
}

describe('SeatGrid', () => {
    it('renders every seat as a button', () => {
        renderGrid();
        expect(screen.getAllByRole('button')).toHaveLength(3);
    });

    it('calls onToggle with the seat id when an available seat is clicked', async () => {
        const onToggle = renderGrid();
        await userEvent.click(screen.getByRole('button', { name: /seat a1, available/i }));
        expect(onToggle).toHaveBeenCalledWith(1);
    });

    it('disables booked seats so they cannot be selected', async () => {
        const onToggle = renderGrid();
        const booked = screen.getByRole('button', { name: /seat a2, booked/i });
        expect(booked).toBeDisabled();
        await userEvent.click(booked);
        expect(onToggle).not.toHaveBeenCalled();
    });

    it('marks selected seats as pressed for assistive technology', () => {
        renderGrid({ selectedIds: new Set([3]) });
        expect(screen.getByRole('button', { name: /seat b1, selected/i })).toHaveAttribute('aria-pressed', 'true');
    });
});