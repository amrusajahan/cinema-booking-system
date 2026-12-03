import { Route, Routes } from 'react-router-dom';
import AdminLayout from './components/admin/AdminLayout';
import PublicLayout from './components/PublicLayout';
import RequireAdmin from './components/admin/RequireAdmin';
import ComingSoon from './pages/admin/ComingSoon';
import DashboardPage from './pages/admin/DashboardPage';
import LoginPage from './pages/admin/LoginPage';
import SeatSelectionPage from './pages/SeatSelectionPage';
import ShowtimesPage from './pages/ShowtimesPage';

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
                    <Route path="bookings" element={<ComingSoon title="Bookings" step={11} />} />
                    <Route path="movies" element={<ComingSoon title="Movies" step={9} />} />
                    <Route path="halls" element={<ComingSoon title="Halls & seats" step={9} />} />
                    <Route path="showtimes" element={<ComingSoon title="Showtimes" step={10} />} />
                </Route>
            </Route>
        </Routes>
    );
}