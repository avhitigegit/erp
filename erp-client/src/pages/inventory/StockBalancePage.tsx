import { useState } from 'react'
import { useStores, useStockBalance, useItemCategories } from '../../hooks/inventory'

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export default function StockBalancePage() {
  const [storeId, setStoreId] = useState('')
  const [categoryId, setCategoryId] = useState('')

  const { data: stores } = useStores()
  const { data: categories } = useItemCategories()
  const { data: balances, isLoading } = useStockBalance(
    { storeId: storeId || undefined, categoryId: categoryId || undefined },
    !!storeId,
  )

  const totalValue = balances?.reduce((s, r) => s + r.totalValue, 0) ?? 0
  const belowReorder = balances?.filter(
    r => r.reorderLevel != null && r.qtyOnHand <= r.reorderLevel,
  ).length ?? 0

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Stock Balance</h1>
        <a
          href="/api/inventory/stock/balance/export"
          className="rounded-lg border border-gray-200 px-4 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
        >
          Export Excel
        </a>
      </div>

      {/* Filters */}
      <div className="mb-4 flex items-center gap-3">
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

        <select
          value={categoryId}
          onChange={e => setCategoryId(e.target.value)}
          className="h-9 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
        >
          <option value="">All Categories</option>
          {categories?.map(c => (
            <option key={c.id} value={c.id}>{c.name}</option>
          ))}
        </select>
      </div>

      {/* Summary cards */}
      {balances && (
        <div className="mb-4 grid grid-cols-3 gap-4">
          <div className="rounded-xl border border-gray-200 bg-white p-4">
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Total Lines</p>
            <p className="mt-1 text-2xl font-bold text-gray-900">{balances.length}</p>
          </div>
          <div className="rounded-xl border border-gray-200 bg-white p-4">
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Total Value (LKR)</p>
            <p className="mt-1 text-2xl font-bold text-gray-900">{fmt(totalValue)}</p>
          </div>
          <div className={`rounded-xl border p-4 ${belowReorder > 0 ? 'border-amber-200 bg-amber-50' : 'border-gray-200 bg-white'}`}>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Below Reorder Level</p>
            <p className={`mt-1 text-2xl font-bold ${belowReorder > 0 ? 'text-amber-700' : 'text-gray-900'}`}>
              {belowReorder}
            </p>
          </div>
        </div>
      )}

      {/* Table */}
      <div className="rounded-xl border border-gray-200 bg-white overflow-hidden">
        {!storeId ? (
          <div className="py-16 text-center text-gray-400 text-sm">
            Select a store to view stock balance
          </div>
        ) : isLoading ? (
          <div className="py-16 text-center text-gray-400 text-sm">Loading…</div>
        ) : !balances || balances.length === 0 ? (
          <div className="py-16 text-center text-gray-400 text-sm">No stock records found</div>
        ) : (
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-gray-100 bg-gray-50">
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Code</th>
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Item Name</th>
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Category</th>
                <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">UOM</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Qty on Hand</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Reorder Lvl</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Avg Cost</th>
                <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Total Value</th>
              </tr>
            </thead>
            <tbody>
              {balances.map(row => {
                const isLow = row.reorderLevel != null && row.qtyOnHand <= row.reorderLevel
                return (
                  <tr
                    key={`${row.itemId}-${row.storeId}`}
                    className={`border-b border-gray-50 ${isLow ? 'bg-amber-50' : 'hover:bg-gray-50'}`}
                  >
                    <td className="px-4 py-3 font-mono text-xs text-gray-600">{row.itemCode}</td>
                    <td className="px-4 py-3 font-medium text-gray-900">
                      {row.itemName}
                      {isLow && (
                        <span className="ml-2 inline-flex rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">
                          Low Stock
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3 text-gray-600">{row.categoryName ?? '—'}</td>
                    <td className="px-4 py-3 text-gray-600">{row.unitOfMeasure}</td>
                    <td className={`px-4 py-3 text-right font-semibold ${isLow ? 'text-amber-700' : 'text-gray-900'}`}>
                      {row.qtyOnHand.toLocaleString()}
                    </td>
                    <td className="px-4 py-3 text-right text-gray-500">
                      {row.reorderLevel != null ? row.reorderLevel : '—'}
                    </td>
                    <td className="px-4 py-3 text-right text-gray-600">{fmt(row.avgCost)}</td>
                    <td className="px-4 py-3 text-right font-semibold text-gray-900">{fmt(row.totalValue)}</td>
                  </tr>
                )
              })}
            </tbody>
            <tfoot>
              <tr className="border-t-2 border-gray-200 bg-gray-50">
                <td colSpan={7} className="px-4 py-3 text-right text-sm font-semibold text-gray-700">
                  Total Value
                </td>
                <td className="px-4 py-3 text-right text-sm font-bold text-gray-900">
                  {fmt(totalValue)}
                </td>
              </tr>
            </tfoot>
          </table>
        )}
      </div>
    </div>
  )
}
