// 7 -> 10, 12.5 -> 20, 25 -> 50, 101 -> 200. Keeps the axis labels readable and the tallest bar below the top.
export function niceMax(value) {
    if (!(value > 0)) return 10;
    const magnitude = 10 ** Math.floor(Math.log10(value));
    const fraction = value / magnitude;
    const nice = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 5 ? 5 : 10;
    return nice * magnitude;
}