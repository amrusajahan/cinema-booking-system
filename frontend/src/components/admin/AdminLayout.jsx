import { Link, NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import {ToastProvider} from "./Toast.jsx";

const NAV = [
    { to: '/admin', label: 'Dashboard', icon: '📊', end: true },
    { to: '/admin/bookings', label: 'Bookings', icon: '🎟️' },
    { to: '/admin/movies', label: 'Movies', icon: '🎬' },
    { to: '/admin/halls', label: 'Halls & seats', icon: '💺' },
    { to: '/admin/showtimes', label: 'Showtimes', icon: '🕒' },
];

const linkClass = ({ isActive }) =>
    `flex items-center gap-3 whitespace-nowrap rounded-lg px-3 py-2 text-sm font-medium transition ${
        isActive ? 'bg-amber-400/15 text-amber-300' : 'text-slate-400 hover:bg-slate-800 hover:text-slate-100'
    }`;

function NavItems() {
    return NAV.map((item) => (
        <NavLink key={item.to} to={item.to} end={item.end} className={linkClass}>
            <span aria-hidden="true">{item.icon}</span>
            {item.label}
        </NavLink>
    ));
}

export default function AdminLayout() {
    const { user, logout } = useAuth();

    return (
        <div className="min-h-screen lg:flex">
            {/* Desktop sidebar */}
            <aside className="hidden w-64 shrink-0 flex-col border-r border-slate-800 bg-slate-900/50 p-4 lg:flex lg:sticky lg:top-0 lg:h-screen">
                <Link to="/admin" className="mb-6 flex items-center gap-2 px-2 text-xl font-bold">
                    <span aria-hidden="true">🎬</span> Cine<span className="text-amber-400">Book</span>
                </Link>
                <nav className="flex flex-1 flex-col gap-1"><NavItems /></nav>
                <div className="space-y-2 border-t border-slate-800 pt-4">
                    <p className="px-2 text-xs text-slate-500">Signed in as <span className="font-semibold text-slate-300">{user.username}</span></p>
                    <Link to="/" className="block rounded-lg px-3 py-2 text-sm text-slate-400 hover:bg-slate-800">View public site ↗</Link>
                    <button onClick={logout} className="w-full rounded-lg px-3 py-2 text-left text-sm text-rose-300 hover:bg-rose-500/10">Sign out</button>
                </div>
            </aside>

            <div className="min-w-0 flex-1">
                {/* Mobile top bar */}
                <header className="border-b border-slate-800 lg:hidden">
                    <div className="flex items-center justify-between px-4 py-3">
                        <span className="font-bold">Cine<span className="text-amber-400">Book</span> Admin</span>
                        <button onClick={logout} className="text-sm text-rose-300">Sign out</button>
                    </div>
                    <nav className="flex gap-1 overflow-x-auto px-3 pb-3"><NavItems /></nav>
                </header>

                <main className="p-4 sm:p-8"><ToastProvider><Outlet /></ToastProvider></main>
            </div>
        </div>
    );
}