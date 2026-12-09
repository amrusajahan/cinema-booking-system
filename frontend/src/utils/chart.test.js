import { describe, expect, it } from 'vitest';
import { niceMax } from './chart';

describe('niceMax', () => {
    it.each([
        [0, 10], [7, 10], [12.5, 20], [25, 50], [51, 100], [100, 100], [101, 200], [1000, 1000],
    ])('rounds %s up to %s', (input, expected) => {
        expect(niceMax(input)).toBe(expected);
    });
});