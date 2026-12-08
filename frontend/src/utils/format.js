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