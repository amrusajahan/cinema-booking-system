import { useEffect, useState } from 'react';
import { listBookings } from '../../api/adminBookingsApi';
import ErrorBanner from '../../components/ErrorBanner';
import BookingDetailModal from '../../components/admin/BookingDetailModal';
import BookingFilters from '../../components/admin/BookingFilters';
import DataTable from '../../components/admin/DataTable';
import PageHeader from '../../components/admin/PageHeader';
import Pagination from '../../components/admin/Pagination';
import StatusBadge from '../../components/admin/StatusBadge';
import { useToast } from '../../components/admin/Toast';
import { useBookingFilters } from '../../hooks/useBookingFilters';
import { usePagedList } from '../../hooks/usePagedList';
import { formatDateTime, formatMoney, seatLabel } from '../../utils/format';

export default function AdminBookingsPage() {
    const { filters, update, clear, activeCount } = useBookingFilters();
    const { data, loading, fetching, error, reload } = usePagedList(listBookings, filters);
    const toast = useToast();
    const [selected, setSelected] = useState(null);

    // A stale or hand-edited URL (?page=99) can land past the last page: jump to the real last one.
    useEffect(() => {
        if (data && data.items.length === 0 && data.totalItems > 0 && data.page > 0) {
            update({ page: data.totalPages - 1 });
        }
    }, [data, update]);

    function handleSort(sortKey) {
        if (filters.sortBy === sortKey) update({ dir: filters.dir === 'asc' ? 'desc' : 'asc' });
        else update({ sortBy: sortKey, dir: sortKey === 'customerName' ? 'asc' : 'desc' });
    }

    function handleCancelled(updated) {
        setSelected(updated);   // the dialog now shows the cancelled state straight from the server's answer
        toast.success(`Booking #${updated.id} cancelled. Seats released.`);
        reload();
    }

    const columns = [
        {
            key: 'id', header: '#',
            // No onClick here: Enter/Space on a button produces a click that bubbles up to the row's
            // handler, so keyboard users get the same action as mouse users.
            render: (b) => (
                <button type="button" aria-label={`Open booking ${b.id}`} className="font-mono text-amber-300 hover:underline">#{b.id}</button>
            ),
        },
        {
            key: 'customer', header: 'Customer', sortKey: 'customerName',
            render: (b) => (<><p className="font-medium">{b.customerName}</p><p className="text-xs text-slate-500">{b.customerEmail}</p></>),
        },
        {
            key: 'show', header: 'Showtime',
            render: (b) => (<><p>{b.movieTitle}</p><p className="text-xs text-slate-500">{formatDateTime(b.showtimeStartsAt)} · {b.hallName}</p></>),
        },
        { key: 'seats', header: 'Seats', render: (b) => <span className="text-slate-300">{b.seats.map(seatLabel).join(', ')}</span> },
        { key: 'total', header: 'Total', sortKey: 'totalAmount', align: 'right', render: (b) => formatMoney(b.totalAmount) },
        { key: 'status', header: 'Status', render: (b) => <StatusBadge status={b.status} /> },
        { key: 'created', header: 'Booked', sortKey: 'createdAt', render: (b) => <span className="text-slate-400">{formatDateTime(b.createdAt)}</span> },
    ];

    return (
        <section>
            <PageHeader title="Bookings" subtitle="Search, review and cancel customer bookings." />

            <BookingFilters filters={filters} onChange={update} onClear={clear} activeCount={activeCount} />

            {error && <div className="mb-4"><ErrorBanner title="Couldn't load bookings" message={error.message} onRetry={reload} /></div>}

            <DataTable
                columns={columns}
                rows={data?.items ?? []}
                rowKey={(b) => b.id}
                loading={loading}
                fetching={fetching}
                onRowClick={setSelected}
                sort={{ by: filters.sortBy, dir: filters.dir }}
                onSort={handleSort}
                emptyMessage={activeCount > 0 ? 'No bookings match these filters.' : 'No bookings yet.'}
            />

            {data && (
                <Pagination page={data.page} totalPages={data.totalPages} totalItems={data.totalItems}
                            size={data.size} onPage={(page) => update({ page })} />
            )}

            {selected && (
                <BookingDetailModal booking={selected} onClose={() => setSelected(null)}
                                    onCancelled={handleCancelled} onStale={reload} />
            )}
        </section>
    );
}