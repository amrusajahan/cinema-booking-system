import { Link, Outlet } from 'react-router-dom';

export default function PublicLayout() {
    return (
        <div className="flex min-h-screen flex-col bg-linear-to-b from-slate-900 via-slate-950 to-slate-950">
            <header className="border-b border-slate-800/80">
                <div className="mx-auto flex max-w-6xl items-center px-4 py-4 sm:px-6">
                    <Link to="/" className="flex items-center gap-2 text-xl font-bold tracking-tight">
                        <span aria-hidden="true">🎬</span>
                        <span>Cine<span className="text-amber-400">Book</span></span>
                    </Link>
                </div>
            </header>

            <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-8 sm:px-6">
                <Outlet />
            </main>

            <footer className="border-t border-slate-800/80 py-4 text-center text-xs text-slate-600">
                <Link to="/admin" className="hover:text-slate-400">Staff login</Link>
            </footer>
        </div>
    );
}