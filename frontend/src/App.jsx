import { Link, Route, Routes } from 'react-router-dom';
import SeatSelectionPage from './pages/SeatSelectionPage';
import ShowtimesPage from './pages/ShowtimesPage';

export default function App() {
  return (
      <div className="min-h-screen bg-linear-to-b from-slate-900 via-slate-950 to-slate-950">
        <header className="border-b border-slate-800/80">
          <div className="mx-auto flex max-w-6xl items-center px-4 py-4 sm:px-6">
            <Link to="/" className="flex items-center gap-2 text-xl font-bold tracking-tight">
              <span aria-hidden="true">🎬</span>
              <span>Cine<span className="text-amber-400">Book</span></span>
            </Link>
          </div>
        </header>

        <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
          <Routes>
            <Route path="/" element={<ShowtimesPage />} />
            <Route path="/showtimes/:showtimeId" element={<SeatSelectionPage />} />
            <Route path="*" element={<p className="text-slate-400">Page not found.</p>} />
          </Routes>
        </main>
      </div>
  );
}