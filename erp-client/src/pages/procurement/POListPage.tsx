import { useState } from 'react'
import { Link } from 'react-router-dom'
import { usePOList } from '../../hooks/procurement'

const STATUSES = ['', 'DRAFT', 'ISSUED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED'] as const

const STATUS_COLORS: Record<string, string> = {
  DRAFT: 'bg-gray-100 text-gray-700',
  ISSUED: 'bg-blue-100 text-blue-700',
  PARTIALLY_RECEIVED: 'bg-yellow-100 text-yellow-700',
  RECEIVED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-red-100 text-red-700',
}

function StatusBadge({ status }: { status: string }) {
  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ${STATUS_COLORS[status] ?? 'bg-gray-100 text-gray-700'}`}
    >
      {status.replace(/_/g, ' ')}
    </span>
  )
}

export default function POListPage() {
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)

  const { data, isLoading } = usePOList({ status: statusFilter || undefined, page, size: 20 })
  const totalPages = data?.totalPages ?? 0

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Purchase Orders</h1>
      </div>

      {/* Status filter tabs */}
      <div className="mb-4 flex flex-wrap gap-1">
        {STATUSES.map(s => (
          <button
            key={s}
            onClick={() => {
              setStatusFilter(s)
              setPage(0)
            }}
            className={`rounded-full px-3 py-1 text-xs font-medium transition-colors ${
              statusFilter === s
                ? 'bg-blue-600 text-white'
                : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
            }`}
          >
            {s === '' ? 'All' : s.replace(/_/g, ' ')}
          </button>
        ))}
      </div>

      <div className="rounded-xl border border-gray-200 bg-white">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-gray-100 bg-gray-50 text-left">
              <th className="px-4 py-3 font-medium text-gray-600">PO Number</th>
              <th className="px-4 py-3 font-medium text-gray-600">Supplier</th>
              <th className="px-4 py-3 font-medium text-gray-600">Type</th>
              <th className="px-4 py-3 text-right font-medium text-gray-600">Total Amount</th>
              <th className="px-4 py-3 font-medium text-gray-600">Status</th>
              <th className="px-4 py-3 font-medium text-gray-600">Order Date</th>
            </tr>
          </thead>
          <tbody>
            {isLoading && (
              <tr>
                <td colSpan={6} className="py-12 text-center text-gray-400">
                  Loading...
                </td>
              </tr>
            )}
            {!isLoading && data?.content.length === 0 && (
              <tr>
                <td colSpan={6} className="py-12 text-center text-gray-400">
                  No purchase orders found
                </td>
              </tr>
            )}
            {data?.content.map(po => (
              <tr key={po.id} className="border-b border-gray-50 hover:bg-gray-50">
                <td className="px-4 py-3">
                  <Link
                    to={`/procurement/purchase-orders/${po.id}`}
                    className="font-mono text-xs font-medium text-blue-600 hover:text-blue-800"
                  >
                    {po.poNumber}
                  </Link>
                </td>
                <td className="px-4 py-3 text-gray-900">{po.supplierName}</td>
                <td className="px-4 py-3 text-gray-500">
                  {po.isDirectPurchase ? 'Direct' : 'From PR'}
                </td>
                <td className="px-4 py-3 text-right tabular-nums text-gray-900">
                  {po.totalAmount.toLocaleString(undefined, { minimumFractionDigits: 2 })}
                </td>
                <td className="px-4 py-3">
                  <StatusBadge status={po.status} />
                </td>
                <td className="px-4 py-3 text-gray-500">{po.orderDate}</td>
              </tr>
            ))}
          </tbody>
        </table>

        {totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-gray-100 px-4 py-3">
            <span className="text-xs text-gray-500">
              Page {page + 1} of {totalPages} &middot; {data?.totalElements} records
            </span>
            <div className="flex gap-2">
              <button
                disabled={page === 0}
                onClick={() => setPage(p => p - 1)}
                className="rounded px-3 py-1 text-xs font-medium disabled:text-gray-300 enabled:hover:bg-gray-100"
              >
                Prev
              </button>
              <button
                disabled={page >= totalPages - 1}
                onClick={() => setPage(p => p + 1)}
                className="rounded px-3 py-1 text-xs font-medium disabled:text-gray-300 enabled:hover:bg-gray-100"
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
