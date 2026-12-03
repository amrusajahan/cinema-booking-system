import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import Spinner from '../Spinner';

// UX guard only. The backend enforces the real rules on every request.
export default function RequireAdmin() {
    const { status, user } = useAuth();
    const location = useLocation();

    if (status === 'checking') {
        return (
            <div className="flex min-h-screen items-center justify-center gap-3 text-slate-400">
                <Spinner className="h-6 w-6" /> Checking your session…
            </div>
        );
    }
    if (status !== 'authenticated' || !user.roles.includes('ADMIN')) {
        // remember where they were headed, so login can send them back
        return <Navigate to="/admin/login" replace state={{ from: location }} />;
    }
    return <Outlet />;   // render whichever child route matched
}