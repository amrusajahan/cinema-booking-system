import { useState } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import ErrorBanner from '../../components/ErrorBanner';
import Spinner from '../../components/Spinner';

export default function LoginPage() {
    const { status, login } = useAuth();
    const location = useLocation();
    const redirectTo = location.state?.from?.pathname ?? '/admin';

    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState(null);

    // Once login() succeeds, status flips to 'authenticated' and this redirect fires.
    if (status === 'authenticated') return <Navigate to={redirectTo} replace />;

    async function handleSubmit(event) {
        event.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            await login(username.trim(), password);
        } catch (err) {
            setError(err);
        } finally {
            setSubmitting(false);
        }
    }

    const inputClass =
        'w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2.5 text-sm text-slate-100 placeholder-slate-500 outline-none transition focus:border-amber-400 focus:ring-2 focus:ring-amber-400/30';

    return (
        <div className="flex min-h-screen items-center justify-center bg-linear-to-b from-slate-900 via-slate-950 to-slate-950 px-4">
            <div className="w-full max-w-sm space-y-6">
                <div className="text-center">
                    <div className="mb-2 text-4xl" aria-hidden="true">🎬</div>
                    <h1 className="text-2xl font-bold">Cine<span className="text-amber-400">Book</span> Admin</h1>
                    <p className="mt-1 text-sm text-slate-400">Sign in to manage the theatre</p>
                </div>

                <form onSubmit={handleSubmit} className="space-y-4 rounded-2xl border border-slate-800 bg-slate-900/60 p-6 backdrop-blur">
                    {error && <ErrorBanner message={error.message} />}

                    <div>
                        <label htmlFor="username" className="mb-1 block text-sm font-medium text-slate-300">Username</label>
                        <input id="username" className={inputClass} autoComplete="username" autoFocus
                               value={username} onChange={(e) => setUsername(e.target.value)} />
                    </div>

                    <div>
                        <label htmlFor="password" className="mb-1 block text-sm font-medium text-slate-300">Password</label>
                        <div className="relative">
                            <input id="password" className={`${inputClass} pr-16`} autoComplete="current-password"
                                   type={showPassword ? 'text' : 'password'}
                                   value={password} onChange={(e) => setPassword(e.target.value)} />
                            <button type="button" onClick={() => setShowPassword((v) => !v)}
                                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                                    className="absolute inset-y-0 right-3 text-xs font-medium text-slate-400 hover:text-amber-300">
                                {showPassword ? 'Hide' : 'Show'}
                            </button>
                        </div>
                    </div>

                    <button type="submit" disabled={submitting || !username.trim() || !password}
                            className="flex w-full items-center justify-center gap-2 rounded-xl bg-amber-400 px-4 py-3 font-semibold text-slate-900 transition hover:bg-amber-300 disabled:cursor-not-allowed disabled:bg-slate-700 disabled:text-slate-400">
                        {submitting ? (<><Spinner /> Signing in…</>) : 'Sign in'}
                    </button>
                </form>

                <p className="text-center text-sm text-slate-500">
                    <Link to="/" className="hover:text-amber-300">← Back to the website</Link>
                </p>
            </div>
        </div>
    );
}