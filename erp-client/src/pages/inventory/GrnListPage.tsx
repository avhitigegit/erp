import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useGrnList, useStores, useConfirmGrn } from '../../hooks/inventory'

const STATUS_COLORS: Record<string, string> = {
  draft: 'bg-gray-100 text-gray-600',
  confirmed: 'bg-green-100 text-green-800',
  voided: 'bg-red-100 text-red-700',
}

function StatusBadge({ status }: { status: string }) {
  const cls = STATUS_COLORS[status] ?? 'bg-gray-100 text-gray-600'
  return (
    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-semibold capitalize ${cls}`}>
      {status}
    </span>
  )
}

export default function GrnListPage() {
  const [storeId, setStoreId] = useState('')
  const [page, setPage] = useState(0)

  const { data: stores } = useStores()
  const { data, isLoading } = useGrnList({ storeId: storeId || undefined, page, size: 15 })
  const confirmGrn = useConfirmGrn()

  const grns = data?.content ?? []
  const totalPages = data?.totalPages ?? 0

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Goods Received Notes (GRN)</h1>
        <Link
          to="/inventory/grns/new"
          className="rounded-lg bg-amber-700 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-800"
        >
          + New GRN
        </Link>
      </div>

      {/* Filter */}
      <div className="mb-4">
        <select
          value={storeId}
          onChange={e => { setStoreId(e.target.value); setPage(0) }}
          className="h-9 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
        >
          <option value="">All Stores</option>
          {stores?.map(s => (
            <option key={s.id} value={s.id}>{s.name}</option>
          ))}
        </select>
      </div>

      {/* Table */}
      <div className="rounded-xl border border-gray-200 bg-white overflow-hidden">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-gray-100 bg-gray-50">
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">GRN No.</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Supplier</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Store</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">PO Ref</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Received Date</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Status</th>
              <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Actions</th>
            </tr>
          </thead>
          <tbody>
            {isLoading ? (
              <tr>
                <td colSpan={7} className="py-12 text-center text-gray-400 text-sm">Loading…</td>
              </tr>
            ) : grns.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-12 text-center text-gray-400 text-sm">No GRNs found</td>
              </tr>
            ) : (
              grns.map(grn => (
                <tr key={grn.id} className="border-b border-gray-50 hover:bg-gray-50">
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-amber-700">{grn.grnNumber}</td>
                  <td className="px-4 py-3 text-gray-900">{grn.supplierName}</td>
                  <td className="px-4 py-3 text-gray-600">{grn.storeName}</td>
                  <td className="px-4 py-3 text-gray-500 font-mono text-xs">{grn.poNumber ?? '—'}</td>
                  <td className="px-4 py-3 text-gray-600">{grn.receivedDate}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={grn.status} />
                  </td>
                  <td className="px-4 py-3 text-right">
                    {grn.status === 'draft' && (
                      <button
                        onClick={() => confirmGrn.mutate(grn.id)}
                        disabled={confirmGrn.isPending}
                        className="rounded-lg bg-green-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-green-700 disabled:opacity-50"
                      >
                        Confirm GRN
                      </button>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>

        {totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-gray-100 px-4 py-3">
            <span className="text-xs text-gray-500">
              Page {page + 1} of {totalPages} — {data?.totalElements} records
            </span>
            <div className="flex gap-2">
              <button
                disabled={page === 0}
                onClick={() => setPage(p => p - 1)}
                className="rounded-lg border border-gray-200 px-3 py-1.5 text-xs font-medium disabled:opacity-40 hover:bg-gray-50"
              >
                Previous
              </button>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => setPage(p => p + 1)}
                className="rounded-lg border border-gray-200 px-3 py-1.5 text-xs font-medium disabled:opacity-40 hover:bg-gray-50"
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
