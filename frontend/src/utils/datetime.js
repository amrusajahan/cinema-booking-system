const pad = (n) => String(n).padStart(2, '0');

// Date -> "2026-12-06T18:30" in the viewer's LOCAL time, the format <input type="datetime-local"> uses.
// Never build this from toISOString(): that is UTC and would shift the show by the viewer's UTC offset.
export function toLocalInputValue(date) {
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
        + `T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

// "2026-12-06T18:30" (local wall-clock) -> "2026-12-06T13:00:00.000Z" (the instant the API stores)
export function localInputToIso(value) {
    const date = new Date(value);   // a date-time string with no offset is parsed as LOCAL time
    return Number.isNaN(date.getTime()) ? null : date.toISOString();
}

export const isoToLocalInput = (iso) => toLocalInputValue(new Date(iso));

// "2026-12-06": groups showtimes by the admin's local calendar day
export const localDayKey = (iso) => isoToLocalInput(iso).slice(0, 10);

// "2026-12-06" (a local calendar day) -> the instant that day STARTS, in the viewer's timezone
export function localDayStartIso(day) {
    const [y, m, d] = day.split('-').map(Number);
    return new Date(y, m - 1, d).toISOString();
}

// ...and the instant the NEXT day starts: an exclusive upper bound, so the whole chosen day is included.
// (new Date handles month overflow: day 32 becomes the 1st of next month.)
export function localDayEndExclusiveIso(day) {
    const [y, m, d] = day.split('-').map(Number);
    return new Date(y, m - 1, d + 1).toISOString();
}

// The viewer's IANA zone, e.g. "Asia/Colombo". The server groups sales into calendar days in this zone.
export const browserTimeZone = () => Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';