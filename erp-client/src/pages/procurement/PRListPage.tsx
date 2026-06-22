import { useState } from 'react'
import { Link } from 'react-router-dom'
import { usePRList } from '../../hooks/procurement'

const STATUSES = ['', 'DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED', 'CANCELLED', 'PO_ISSUED'] as const

const STATUS_COLORS: Record<string, string> = {
  DRAFT: 'bg-gray-100 text-gray-700',
  SUBMITTED: 'bg-yellow-100 text-yellow-700',
  APPROVED: 'bg-green-100 text-green-700',
  REJECTED: 'bg-red-100 text-red-700',
  CANCELLED: 'bg-red-100 text-red-700',
  PO_ISSUED: 'bg-purple-100 text-purple-700',
  QUOTED: 'bg-blue-100 text-blue-700',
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

export default function PRListPage() {
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)

  const { data, isLoading } = usePRList({ status: statusFilter || undefined, page, size: 20 })
  const totalPages = data?.totalPages ?? 0

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Purchase Requisitions</h1>
        <Link
          to="/procurement/requisitions/new"
          className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
        >
          New Requisition
        </Link>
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
              <th className="px-4 py-3 font-medium text-gray-600">PR Number</th>
              <th className="px-4 py-3 font-medium text-gray-600">Purpose</th>
              <th className="px-4 py-3 font-medium text-gray-600">Status</th>
              <th className="px-4 py-3 font-medium text-gray-600">Needed By</th>
              <th className="px-4 py-3 font-medium text-gray-600">Created</th>
            </tr>
          </thead>
          <tbody>
            {isLoading && (
              <tr>
                <td colSpan={5} className="py-12 text-center text-gray-400">
                  Loading...
                </td>
              </tr>
            )}
            {!isLoading && data?.content.length === 0 && (
              <tr>
                <td colSpan={5} className="py-12 text-center text-gray-400">
                  No requisitions found
                </td>
              </tr>
            )}
            {data?.content.map(pr => (
              <tr key={pr.id} className="border-b border-gray-50 hover:bg-gray-50">
                <td className="px-4 py-3">
                  <Link
                    to={`/procurement/requisitions/${pr.id}`}
                    className="font-mono text-xs font-medium text-blue-600 hover:text-blue-800"
                  >
                    {pr.prNumber}
                  </Link>
                </td>
                <td className="px-4 py-3 text-gray-900">{pr.purpose}</td>
                <td className="px-4 py-3">
                  <StatusBadge status={pr.status} />
                </td>
                <td className="px-4 py-3 text-gray-600">{pr.neededBy}</td>
                <td className="px-4 py-3 text-gray-500">
                  {new Date(pr.createdAt).toLocaleDateString()}
                </td>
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
