// columns: [{ key, header, render(row), sortKey?, align? }]   sort: { by, dir }   onSort(sortKey)
export default function DataTable({
                                      columns, rows, rowKey, loading = false, fetching = false,
                                      emptyMessage = 'Nothing to show.', onRowClick, sort, onSort,
                                  }) {
    return (
        <div className="overflow-x-auto rounded-2xl border border-slate-800 bg-slate-900/40">
            <table className="w-full min-w-[52rem] text-left text-sm" aria-busy={loading || fetching}>
                <thead className="border-b border-slate-800 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                    {columns.map((col) => {
                        const sorted = col.sortKey && sort?.by === col.sortKey;
                        const ariaSort = col.sortKey ? (sorted ? (sort.dir === 'asc' ? 'ascending' : 'descending') : 'none') : undefined;
                        return (
                            <th key={col.key} scope="col" aria-sort={ariaSort}
                                className={`px-4 py-3 font-medium ${col.align === 'right' ? 'text-right' : ''}`}>
                                {col.sortKey ? (
                                    <button type="button" onClick={() => onSort(col.sortKey)}
                                            className="inline-flex items-center gap-1 uppercase tracking-wide hover:text-slate-300">
                                        {col.header}
                                        <span aria-hidden="true" className="w-3">{sorted ? (sort.dir === 'asc' ? '↑' : '↓') : ''}</span>
                                    </button>
                                ) : col.header}
                            </th>
                        );
                    })}
                </tr>
                </thead>

                <tbody className={`divide-y divide-slate-800 transition-opacity ${fetching && !loading ? 'opacity-60' : ''}`}>
                {loading && [1, 2, 3, 4, 5].map((n) => (
                    <tr key={n} className="animate-pulse">
                        {columns.map((col) => <td key={col.key} className="px-4 py-4"><div className="h-4 w-3/4 rounded bg-slate-800" /></td>)}
                    </tr>
                ))}

                {!loading && rows.map((row) => (
                    <tr key={rowKey(row)} onClick={onRowClick ? () => onRowClick(row) : undefined}
                        className={onRowClick ? 'cursor-pointer hover:bg-slate-800/40' : undefined}>
                        {columns.map((col) => (
                            <td key={col.key} className={`px-4 py-3 align-top ${col.align === 'right' ? 'text-right' : ''}`}>
                                {col.render(row)}
                            </td>
                        ))}
                    </tr>
                ))}

                {!loading && rows.length === 0 && (
                    <tr><td colSpan={columns.length} className="px-4 py-12 text-center text-slate-400">{emptyMessage}</td></tr>
                )}
                </tbody>
            </table>
        </div>
    );
}