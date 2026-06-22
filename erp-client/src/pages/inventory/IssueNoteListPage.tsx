import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useIssueNoteList, useStores, useConfirmIssueNote } from '../../hooks/inventory'

const STATUS_COLORS: Record<string, string> = {
  draft: 'bg-gray-100 text-gray-600',
  issued: 'bg-blue-100 text-blue-800',
  voided: 'bg-red-100 text-red-700',
}

const TYPE_LABELS: Record<string, string> = {
  project_site: 'Project Site',
  employee: 'Employee',
  vehicle: 'Vehicle',
  other: 'Other',
}

function StatusBadge({ status }: { status: string }) {
  const cls = STATUS_COLORS[status] ?? 'bg-gray-100 text-gray-600'
  return (
    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-semibold capitalize ${cls}`}>
      {status}
    </span>
  )
}

export default function IssueNoteListPage() {
  const [storeId, setStoreId] = useState('')
  const [page, setPage] = useState(0)

  const { data: stores } = useStores()
  const { data, isLoading } = useIssueNoteList({ storeId: storeId || undefined, page, size: 15 })
  const confirmIssue = useConfirmIssueNote()

  const notes = data?.content ?? []
  const totalPages = data?.totalPages ?? 0

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Issue Notes</h1>
        <Link
          to="/inventory/issue-notes/new"
          className="rounded-lg bg-amber-700 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-800"
        >
          + New Issue Note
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
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Issue No.</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Store</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Issued To</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Purpose</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Date</th>
              <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Status</th>
              <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Actions</th>
            </tr>
          </thead>
          <tbody>
            {isLoading ? (
              <tr>
                <td colSpan={7} className="py-12 text-center text-gray-400 text-sm">Loading…</td>
              </tr>
            ) : notes.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-12 text-center text-gray-400 text-sm">No issue notes found</td>
              </tr>
            ) : (
              notes.map(note => (
                <tr key={note.id} className="border-b border-gray-50 hover:bg-gray-50">
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-amber-700">{note.issueNumber}</td>
                  <td className="px-4 py-3 text-gray-600">{note.storeName}</td>
                  <td className="px-4 py-3">
                    <div className="text-gray-900">{note.issuedToLabel}</div>
                    <div className="text-xs text-gray-400">{TYPE_LABELS[note.issuedToType] ?? note.issuedToType}</div>
                  </td>
                  <td className="px-4 py-3 text-gray-600 max-w-xs truncate">{note.purpose}</td>
                  <td className="px-4 py-3 text-gray-600">{note.issuedDate}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={note.status} />
                  </td>
                  <td className="px-4 py-3 text-right">
                    {note.status === 'draft' && (
                      <button
                        onClick={() => confirmIssue.mutate(note.id)}
                        disabled={confirmIssue.isPending}
                        className="rounded-lg bg-blue-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
                      >
                        Confirm Issue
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
