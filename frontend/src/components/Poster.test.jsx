import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import Poster from './Poster';

describe('Poster', () => {
    it('shows the image, with alt text', () => {
        render(<Poster url="/api/posters/a.png" title="Dune" />);
        expect(screen.getByRole('img', { name: 'Dune poster' })).toHaveAttribute('src', expect.stringContaining('/api/posters/a.png'));
    });

    it('falls back to a title card when there is no poster', () => {
        render(<Poster url={null} title="Dune" />);
        expect(screen.getByRole('img', { name: /dune \(no poster\)/i })).toBeInTheDocument();
    });

    it('falls back when the image fails to load, and retries when the url changes', () => {
        const { rerender } = render(<Poster url="/api/posters/a.png" title="Dune" />);
        fireEvent.error(screen.getByRole('img', { name: 'Dune poster' }));
        expect(screen.getByRole('img', { name: /no poster/i })).toBeInTheDocument();

        rerender(<Poster url="/api/posters/b.png" title="Dune" />);   // a new upload
        expect(screen.getByRole('img', { name: 'Dune poster' })).toBeInTheDocument();
    });
});