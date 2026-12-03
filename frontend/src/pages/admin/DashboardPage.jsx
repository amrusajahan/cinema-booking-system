import { useAuth } from '../../auth/AuthContext';

export default function DashboardPage() {
    const { user } = useAuth();
    return (
        <section className="space-y-6">
            <div>
                <h1 className="text-3xl font-bold">Welcome back, {user.username} 👋</h1>
                <p className="text-slate-400">Here's where you'll run the theatre.</p>
            </div>
            <div className="rounded-2xl border border-dashed border-slate-700 p-8 text-center text-slate-400">
                Revenue, occupancy, and upcoming-show stats will appear here in Step 12.
            </div>
        </section>
    );
}