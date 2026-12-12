import '@testing-library/jest-dom/vitest';

// jsdom has no URL.createObjectURL; the poster preview uses it.
URL.createObjectURL = () => 'blob:preview';
URL.revokeObjectURL = () => {};