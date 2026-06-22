import { useState } from 'react'
import type { BankAccount, BankTransaction } from '../../types/finance'
import { useBankAccounts, useBankTransactions, useMarkReconciled } from '../../hooks/finance'

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2 })
}

const TYPE_COLORS: Record<string, string> = {
  credit: 'bg-green-100 text-green-700',
  debit: 'bg-red-100 text-red-700',
  opening: 'bg-gray-100 text-gray-600',
}

function AccountCard({ a, selected, onClick }: { a: BankAccount; selected: boolean; onClick: () => void }) {
  return (
    <button
      onClick={onClick}
      className={`w-full text-left p-4 rounded-xl border-2 transition-all ${selected ? 'border-amber-600 bg-amber-50' : 'border-gray-200 bg-white hover:border-amber-300'}`}
    >
      <div className="flex justify-between items-start mb-1">
        <span className="font-semibold text-gray-800">{a.accountName}</span>
        {!a.isActive && <span className="text-xs px-2 py-0.5 rounded-full bg-gray-100 text-gray-500">inactive</span>}
      </div>
      {a.bankName && <div className="text-xs text-gray-500">{a.bankName}</div>}
      {a.accountNumber && <div className="text-xs text-gray-400 font-mono">{a.accountNumber}</div>}
      <div className="mt-2 text-lg font-bold text-gray-900">LKR {fmt(a.currentBalance)}</div>
    </button>
  )
}

function TxRow({ tx, onReconcile }: { tx: BankTransaction; onReconcile: () => void }) {
  const isCredit = tx.type === 'credit'
  return (
    <tr className={`border-b hover:bg-gray-50 ${tx.isReconciled ? 'opacity-70' : ''}`}>
      <td className="py-2 px-3 text-sm">{tx.transactionDate}</td>
      <td className="py-2 px-3">
        <span className={`text-xs px-2 py-0.5 rounded-full font-medium capitalize ${TYPE_COLORS[tx.type] ?? 'bg-gray-100 text-gray-600'}`}>
          {tx.type}
        </span>
      </td>
      <td className="py-2 px-3 text-sm text-gray-700">{tx.description ?? '—'}</td>
      <td className="py-2 px-3 text-sm font-mono text-gray-500">{tx.statementReference ?? '—'}</td>
      <td className="py-2 px-3 text-sm text-gray-500 capitalize">{tx.sourceType?.replace('_', ' ') ?? '—'}</td>
      <td className={`py-2 px-3 text-sm text-right font-medium ${isCredit ? 'text-green-700' : 'text-red-700'}`}>
        {isCredit ? '+' : '-'}{fmt(tx.amount)}
      </td>
      <td className="py-2 px-3 text-center">
        {tx.isReconciled ? (
          <span className="text-xs px-2 py-0.5 bg-green-100 text-green-700 rounded-full">Reconciled</span>
        ) : (
          <button
            onClick={onReconcile}
            className="text-xs px-2 py-0.5 border border-gray-300 text-gray-600 rounded hover:bg-gray-50"
          >
            Mark Reconciled
          </button>
        )}
      </td>
    </tr>
  )
}

export default function BankPage() {
  const [selectedAccountId, setSelectedAccountId] = useState('')
  const [page, setPage] = useState(0)

  const { data: accounts = [], isLoading: loadingAccounts } = useBankAccounts()
  const { data: txPage, isLoading: loadingTx } = useBankTransactions(selectedAccountId, { page, size: 30 })
  const markReconciled = useMarkReconciled()

  const transactions = txPage?.content ?? []
  const totalPages = txPage?.totalPages ?? 1
  const selectedAccount = accounts.find((a: BankAccount) => a.id === selectedAccountId)

  function handleSelectAccount(id: string) {
    setSelectedAccountId(id)
    setPage(0)
  }

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Bank Accounts</h1>

      {/* Account cards */}
      {loadingAccounts ? (
        <div className="text-gray-500">Loading accounts…</div>
      ) : accounts.length === 0 ? (
        <div className="text-gray-500">No bank accounts configured.</div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 mb-8">
          {accounts.map((a: BankAccount) => (
            <AccountCard
              key={a.id}
              a={a}
              selected={selectedAccountId === a.id}
              onClick={() => handleSelectAccount(a.id)}
            />
          ))}
        </div>
      )}

      {/* Transactions panel */}
      {selectedAccount && (
        <div className="bg-white rounded-xl border border-gray-200">
          <div className="flex items-center justify-between p-4 border-b">
            <span className="font-semibold text-gray-800">
              {selectedAccount.accountName} — Transactions
            </span>
            <span className="text-sm text-gray-500">
              Balance: <span className="font-semibold text-gray-900">LKR {fmt(selectedAccount.currentBalance)}</span>
            </span>
          </div>

          {loadingTx ? (
            <div className="p-6 text-gray-500">Loading transactions…</div>
          ) : transactions.length === 0 ? (
            <div className="p-6 text-gray-500">No transactions found.</div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
                  <tr>
                    <th className="py-2 px-3 text-left">Date</th>
                    <th className="py-2 px-3 text-left">Type</th>
                    <th className="py-2 px-3 text-left">Description</th>
                    <th className="py-2 px-3 text-left">Ref</th>
                    <th className="py-2 px-3 text-left">Source</th>
                    <th className="py-2 px-3 text-right">Amount</th>
                    <th className="py-2 px-3 text-center">Reconciliation</th>
                  </tr>
                </thead>
                <tbody>
                  {transactions.map((tx: BankTransaction) => (
                    <TxRow
                      key={tx.id}
                      tx={tx}
                      onReconcile={() => markReconciled.mutate(tx.id)}
                    />
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {totalPages > 1 && (
            <div className="flex items-center justify-between p-3 border-t bg-gray-50">
              <button disabled={page === 0} onClick={() => setPage(p => p - 1)} className="text-sm px-3 py-1 border rounded disabled:opacity-40 hover:bg-white">
                Previous
              </button>
              <span className="text-sm text-gray-600">Page {page + 1} of {totalPages}</span>
              <button disabled={page >= totalPages - 1} onClick={() => setPage(p => p + 1)} className="text-sm px-3 py-1 border rounded disabled:opacity-40 hover:bg-white">
                Next
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
