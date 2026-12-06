import { describe, expect, it } from 'vitest';
import { isoToLocalInput, localDayKey, localInputToIso, toLocalInputValue } from './datetime';

describe('datetime helpers', () => {
    it('formats a local Date as a datetime-local value, using local getters', () => {
        // Built with the LOCAL constructor, so this holds in every timezone.
        expect(toLocalInputValue(new Date(2026, 11, 6, 18, 5))).toBe('2026-12-06T18:05');
    });

    it('round-trips: ISO -> input value -> ISO gives the same instant', () => {
        const iso = '2026-12-06T13:00:00.000Z';
        expect(localInputToIso(isoToLocalInput(iso))).toBe(iso);
    });

    it('converts local wall-clock input to the matching UTC instant', () => {
        expect(localInputToIso('2026-12-06T18:30')).toBe(new Date(2026, 11, 6, 18, 30).toISOString());
    });

    it('returns null for an empty or invalid value', () => {
        expect(localInputToIso('')).toBeNull();
    });

    it('groups by the local calendar day', () => {
        const lateEvening = new Date(2026, 11, 6, 23, 30).toISOString();
        expect(localDayKey(lateEvening)).toBe('2026-12-06');
    });
});