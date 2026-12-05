// Mirrors the backend's row labelling: 1 -> ["A"], 3 -> ["A","B","C"].
export const rowLabels = (count) =>
    Array.from({ length: count }, (_, i) => String.fromCharCode(65 + i));