const dayFmt = new Intl.DateTimeFormat(undefined, { weekday: 'short', month: 'short', day: 'numeric' });
const timeFmt = new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' });
const moneyFmt = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

// The API sends UTC instants ("2026-12-03T08:30:00Z"); Intl renders them in the viewer's timezone.
export const formatDay = (iso) => dayFmt.format(new Date(iso));
export const formatTime = (iso) => timeFmt.format(new Date(iso));
export const formatMoney = (amount) => moneyFmt.format(amount);

export const seatLabel = (seat) => `${seat.rowLabel}${seat.seatNumber}`;

const dateTimeFmt = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });
export const formatDateTime = (iso) => dateTimeFmt.format(new Date(iso));

const compactMoneyFmt = new Intl.NumberFormat('en-US', {
    style: 'currency', currency: 'USD', notation: 'compact', maximumFractionDigits: 1,
});
export const formatMoneyCompact = (amount) => compactMoneyFmt.format(amount);

// "2026-12-08" (a calendar-day key from the API) -> "Dec 8". Built from parts, never new Date("2026-12-08"),
// because that string would be read as UTC midnight and could display the previous day.
const shortDayFmt = new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' });
export const formatDayKey = (key) => {
    const [y, m, d] = key.split('-').map(Number);
    return shortDayFmt.format(new Date(y, m - 1, d));
};