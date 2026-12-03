import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../api/httpClient';
import { login } from '../../api/authApi';
import { AuthProvider } from '../../auth/AuthContext';
import LoginPage from './LoginPage';

vi.mock('../../api/authApi', () => ({ login: vi.fn(), fetchMe: vi.fn() }));

function renderLogin() {
    render(
        <MemoryRouter initialEntries={['/admin/login']}>
            <AuthProvider>
                <Routes>
                    <Route path="/admin/login" element={<LoginPage />} />
                    <Route path="/admin" element={<p>Admin home</p>} />
                </Routes>
            </AuthProvider>
        </MemoryRouter>,
    );
}

async function fillAndSubmit(user) {
    await user.type(screen.getByLabelText(/username/i), 'admin');
    await user.type(screen.getByLabelText(/^password$/i), 'secret-pass');
    await user.click(screen.getByRole('button', { name: /^sign in$/i }));
}

describe('LoginPage', () => {
    beforeEach(() => vi.resetAllMocks());
    afterEach(() => sessionStorage.clear());

    it('shows the server message when credentials are wrong', async () => {
        const user = userEvent.setup();
        login.mockRejectedValue(new ApiError({ status: 401, code: 'INVALID_CREDENTIALS', message: 'Invalid username or password.' }));

        renderLogin();
        await fillAndSubmit(user);

        expect(await screen.findByRole('alert')).toHaveTextContent(/invalid username or password/i);
    });

    it('stores the token and redirects to the dashboard on success', async () => {
        const user = userEvent.setup();
        login.mockResolvedValue({ token: 'jwt-123', username: 'admin', roles: ['ADMIN'] });

        renderLogin();
        await fillAndSubmit(user);

        expect(await screen.findByText('Admin home')).toBeInTheDocument();
        expect(login).toHaveBeenCalledWith('admin', 'secret-pass');
        expect(sessionStorage.getItem('cinema.admin.token')).toBe('jwt-123');
    });

    it('keeps the button disabled until both fields are filled', () => {
        renderLogin();
        expect(screen.getByRole('button', { name: /^sign in$/i })).toBeDisabled();
    });
});