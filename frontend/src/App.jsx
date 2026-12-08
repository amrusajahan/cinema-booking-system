import { Route, Routes } from 'react-router-dom';
import AdminLayout from './components/admin/AdminLayout';
import PublicLayout from './components/PublicLayout';
import RequireAdmin from './components/admin/RequireAdmin';
import ComingSoon from './pages/admin/ComingSoon';
import DashboardPage from './pages/admin/DashboardPage';
import LoginPage from './pages/admin/LoginPage';
import SeatSelectionPage from './pages/SeatSelectionPage';
import ShowtimesPage from './pages/ShowtimesPage';
import HallsPage from './pages/admin/HallsPage';
import MoviesPage from './pages/admin/MoviesPage';
import AdminShowtimesPage from './pages/admin/AdminShowtimesPage';
import AdminBookingsPage from './pages/admin/AdminBookingsPage';

export default function App() {
    return (
        <Routes>
            <Route element={<PublicLayout />}>
                <Route path="/" element={<ShowtimesPage />} />
                <Route path="/showtimes/:showtimeId" element={<SeatSelectionPage />} />
                <Route path="*" element={<p className="text-slate-400">Page not found.</p>} />
            </Route>

            <Route path="/admin/login" element={<LoginPage />} />

            <Route path="/admin" element={<RequireAdmin />}>
                <Route element={<AdminLayout />}>
                    <Route index element={<DashboardPage />} />
                    {/*<Route path="bookings" element={<ComingSoon title="Bookings" step={11} />} />*/}
                    <Route path="bookings" element={<AdminBookingsPage />} />
                    <Route path="showtimes" element={<AdminShowtimesPage />} />
                    <Route path="movies" element={<MoviesPage />} />
                    <Route path="halls" element={<HallsPage />} />
                </Route>
            </Route>
        </Routes>
    );
}