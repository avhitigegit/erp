import { useState } from 'react'
import { useStores, useStockLedger, useItemSearch } from '../../hooks/inventory'
import { useDebounce } from '../../hooks/useDebounce'

const DOC_LABELS: Record<string, string> = {
  GRN: 'GRN',
  ISSUE: 'Issue',
  TRANSFER_IN: 'Transfer In',
  TRANSFER_OUT: 'Transfer Out',
  ADJUSTMENT: 'Adjustment',
  RETURN: 'Return',
}

const DOC_COLORS: Record<string, string> = {
  GRN: 'bg-green-100 text-green-800',
  ISSUE: 'bg-blue-100 text-blue-800',
  TRANSFER_IN: 'bg-purple-100 text-purple-800',
  TRANSFER_OUT: 'bg-orange-100 text-orange-800',
  ADJUSTMENT: 'bg-yellow-100 text-yellow-800',
  RETURN: 'bg-gray-100 text-gray-600',
}

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function qty(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 3, maximumFractionDigits: 3 })
}

function ItemSearch({
  onSelect,
}: {
  onSelect: (item: { id: string; name: string }) => void
}) {
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [selected, setSelected] = useState('')
  const debouncedQuery = useDebounce(query, 300)
  const { data } = useItemSearch(debouncedQuery)

  return (
    <div className="relative">
      <input
        type="text"
        placeholder="Search item…"
        value={selected || query}
        onChange={e => {
          setQuery(e.target.value)
          setSelected('')
          setOpen(true)
        }}
        onFocus={() => setOpen(true)}
        onBlur={() => setTimeout(() => setOpen(false), 150)}
        className="h-9 w-56 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
      />
      {open && data && data.content.length > 0 && (
        <ul className="absolute z-20 mt-1 w-72 max-h-48 overflow-auto rounded-lg border border-gray-200 bg-white shadow-lg">
          {data.content.map(item => (
            <li
              key={item.id}
              onMouseDown={() => {
                onSelect({ id: item.id, name: item.name })
                setSelected(item.name)
                setQuery('')
                setOpen(false)
              }}
              className="cursor-pointer px-3 py-2 text-sm hover:bg-amber-50"
            >
              <span className="font-medium">{item.name}</span>
              <span className="ml-2 text-xs text-gray-400">{item.code}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

export default function StockLedgerPage() {
  const [itemId, setItemId] = useState('')
  const [itemName, setItemName] = useState('')
  const [storeId, setStoreId] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')

  const { data: stores } = useStores()
  const { data: ledger, isLoading } = useStockLedger(
    { itemId, storeId, from: from || undefined, to: to || undefined },
    !!itemId && !!storeId,
  )

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold text-gray-900">Stock Ledger</h1>

      {/* Filters */}
      <div className="mb-4 flex items-center gap-3 flex-wrap">
        <ItemSearch
          onSelect={item => {
            setItemId(item.id)
            setItemName(item.name)
          }}
        />

        <select
          value={storeId}
          onChange={e => setStoreId(e.target.value)}
          className="h-9 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
        >
          <option value="">— Select Store —</option>
          {stores?.map(s => (
            <option key={s.id} value={s.id}>{s.name}</option>
          ))}
        </select>

        <div className="flex items-center gap-2">
          <label className="text-xs text-gray-500">From</label>
          <input
            type="date"
            value={from}
            onChange={e => setFrom(e.target.value)}
            className="h-9 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
          />
        </div>

        <div className="flex items-center gap-2">
          <label className="text-xs text-gray-500">To</label>
          <input
            type="date"
            value={to}
            onChange={e => setTo(e.target.value)}
            className="h-9 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
          />
        </div>
      </div>

      {/* Current selection info */}
      {itemId && (
        <div className="mb-3 text-sm text-gray-600">
          Showing ledger for: <span className="font-semibold text-gray-900">{itemName}</span>
          {storeId && stores && (
            <> · <span className="font-semibold text-gray-900">
              {stores.find(s => s.id === storeId)?.name}
            </span></>
          )}
        </div>
      )}

      {/* Table */}
      <div className="rounded-xl border border-gray-200 bg-white overflow-hidden">
        {!itemId || !storeId ? (
          <div className="py-16 text-center text-gray-400 text-sm">
            Select an item and a store to view the ledger
          </div>
        ) : isLoading ? (
          <div className="py-16 text-center text-gray-400 text-sm">Loading…</div>
        ) : !ledger || ledger.length === 0 ? (
          <div className="py-16 text-center text-gray-400 text-sm">
            No ledger entries found for this selection
          </div>
        ) : (
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-gray-100 bg-gray-50">
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Date</th>
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Type</th>
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Reference</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Qty In</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Qty Out</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Balance</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Unit Cost</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Avg Cost</th>
              </tr>
            </thead>
            <tbody>
              {ledger.map(entry => (
                <tr key={entry.id} className="border-b border-gray-50 hover:bg-gray-50">
                  <td className="px-4 py-3 text-gray-600">
                    {new Date(entry.transactionDate).toLocaleDateString('en-LK')}
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex rounded-full px-2 py-0.5 text-xs font-semibold ${DOC_COLORS[entry.docType] ?? 'bg-gray-100 text-gray-600'}`}
                    >
                      {DOC_LABELS[entry.docType] ?? entry.docType}
                    </span>
                  </td>
                  <td className="px-4 py-3 font-mono text-xs text-gray-500">
                    {entry.docNumber ?? entry.docId.slice(0, 8) + '…'}
                  </td>
                  <td className={`px-4 py-3 text-right ${entry.qtyIn > 0 ? 'font-semibold text-green-700' : 'text-gray-300'}`}>
                    {entry.qtyIn > 0 ? qty(entry.qtyIn) : '—'}
                  </td>
                  <td className={`px-4 py-3 text-right ${entry.qtyOut > 0 ? 'font-semibold text-red-600' : 'text-gray-300'}`}>
                    {entry.qtyOut > 0 ? qty(entry.qtyOut) : '—'}
                  </td>
                  <td className="px-4 py-3 text-right font-semibold text-gray-900">
                    {qty(entry.runningBalance)}
                  </td>
                  <td className="px-4 py-3 text-right text-gray-600">{fmt(entry.unitCost)}</td>
                  <td className="px-4 py-3 text-right text-gray-500">{fmt(entry.runningAvgCost)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}
