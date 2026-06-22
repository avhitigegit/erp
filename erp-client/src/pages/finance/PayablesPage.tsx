import { useState } from 'react'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import type { SupplierPayable } from '../../types/finance'
import {
  usePayables,
  useAgeingSummary,
  useRecordPayment,
  useBankAccounts,
} from '../../hooks/finance'
import { useAllSuppliers } from '../../hooks/procurement'

const STATUSES = ['', 'outstanding', 'overdue', 'paid', 'partial']

const allocationSchema = z.object({
  payableId: z.string(),
  allocatedAmount: z.string(),
})
const paymentSchema = z.object({
  supplierId: z.string().min(1, 'Select a supplier'),
  paymentDate: z.string().min(1, 'Required'),
  paymentMethod: z.enum(['bank_transfer', 'cheque', 'cash', 'other']),
  bankAccountId: z.string(),
  totalAmount: z.string().min(1, 'Required'),
  reference: z.string(),
  notes: z.string(),
  allocations: z.array(allocationSchema),
})
type PaymentForm = z.infer<typeof paymentSchema>

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2 })
}

function today() {
  return new Date().toISOString().slice(0, 10)
}

function isOverdue(dueDate: string) {
  return new Date(dueDate) < new Date(today())
}

function AgeingCard({ label, amount, color }: { label: string; amount: number; color: string }) {
  return (
    <div className={`bg-white rounded-xl border-l-4 ${color} p-4 shadow-sm`}>
      <div className="text-xs text-gray-500 mb-1">{label}</div>
      <div className="text-xl font-bold text-gray-900">LKR {fmt(amount)}</div>
    </div>
  )
}

export default function PayablesPage() {
  const [supplierId, setSupplierId] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [showPayment, setShowPayment] = useState(false)
  const [openPayables, setOpenPayables] = useState<SupplierPayable[]>([])

  const { data: ageing } = useAgeingSummary()
  const { data: payablesPage, isLoading } = usePayables({ supplierId: supplierId || undefined, status: status || undefined, page, size: 20 })
  const { data: suppliersPage } = useAllSuppliers()
  const suppliers = suppliersPage?.content ?? []
  const { data: bankAccounts = [] } = useBankAccounts()
  const recordPayment = useRecordPayment()

  const payables = payablesPage?.content ?? []
  const totalPages = payablesPage?.totalPages ?? 1

  const { register, handleSubmit, control, reset, watch, setValue, formState: { errors } } = useForm<PaymentForm>({
    resolver: zodResolver(paymentSchema),
    defaultValues: {
      supplierId: '',
      paymentDate: today(),
      paymentMethod: 'bank_transfer',
      bankAccountId: '',
      totalAmount: '',
      reference: '',
      notes: '',
      allocations: [],
    },
  })
  const { fields, replace } = useFieldArray({ control, name: 'allocations' })

  const watchSupplierId = watch('supplierId')

  async function onSupplierChange(sid: string) {
    setValue('supplierId', sid)
    if (!sid) { replace([]); setOpenPayables([]); return }
    // load open payables for this supplier directly
    const result = await import('../../api/finance').then(m =>
      m.listPayables({ supplierId: sid, status: 'outstanding', size: 50 })
    )
    const items = result.content ?? []
    setOpenPayables(items)
    replace(items.map(p => ({ payableId: p.id, allocatedAmount: p.outstandingBalance.toFixed(2) })))
    const total = items.reduce((s, p) => s + p.outstandingBalance, 0)
    setValue('totalAmount', total.toFixed(2))
  }

  function onSubmitPayment(values: PaymentForm) {
    recordPayment.mutate({
      supplierId: values.supplierId,
      paymentDate: values.paymentDate,
      paymentMethod: values.paymentMethod,
      bankAccountId: values.bankAccountId || undefined,
      totalAmount: Number(values.totalAmount),
      reference: values.reference || undefined,
      notes: values.notes || undefined,
      allocations: values.allocations
        .filter(a => Number(a.allocatedAmount) > 0)
        .map(a => ({ payableId: a.payableId, allocatedAmount: Number(a.allocatedAmount) })),
    }, {
      onSuccess: () => {
        setShowPayment(false)
        reset()
        setOpenPayables([])
      },
    })
  }

  const paymentMethod = watch('paymentMethod')

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Supplier Payables</h1>
        <div className="flex gap-2">
          <button
            onClick={() => setShowPayment(true)}
            className="px-4 py-2 bg-amber-600 text-white rounded-lg text-sm font-medium hover:bg-amber-700"
          >
            Record Payment
          </button>
          <a
            href="/api/finance/payables/export"
            className="px-4 py-2 border border-gray-300 rounded-lg text-sm font-medium text-gray-700 hover:bg-gray-50"
          >
            Export Excel
          </a>
        </div>
      </div>

      {/* Ageing cards */}
      {ageing && (
        <div className="grid grid-cols-2 lg:grid-cols-5 gap-4 mb-6">
          <AgeingCard label="Current" amount={ageing.current} color="border-green-500" />
          <AgeingCard label="1–30 days overdue" amount={ageing.overdue30} color="border-amber-400" />
          <AgeingCard label="31–60 days overdue" amount={ageing.overdue60} color="border-orange-500" />
          <AgeingCard label="60+ days overdue" amount={ageing.overdue90Plus} color="border-red-500" />
          <AgeingCard label="Total Outstanding" amount={ageing.totalOutstanding} color="border-gray-400" />
        </div>
      )}

      {/* Filters */}
      <div className="flex gap-3 mb-4">
        <select
          value={supplierId}
          onChange={e => { setSupplierId(e.target.value); setPage(0) }}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          <option value="">All Suppliers</option>
          {suppliers.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
        </select>
        <select
          value={status}
          onChange={e => { setStatus(e.target.value); setPage(0) }}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          {STATUSES.map(s => <option key={s} value={s}>{s === '' ? 'All Statuses' : s}</option>)}
        </select>
      </div>

      {/* Table */}
      <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
              <tr>
                <th className="py-2 px-3 text-left">Supplier</th>
                <th className="py-2 px-3 text-left">Source</th>
                <th className="py-2 px-3 text-left">Reference</th>
                <th className="py-2 px-3 text-right">Original</th>
                <th className="py-2 px-3 text-right">Outstanding</th>
                <th className="py-2 px-3 text-left">Due Date</th>
                <th className="py-2 px-3 text-left">Status</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td colSpan={7} className="py-8 text-center text-gray-500">Loading…</td></tr>
              ) : payables.length === 0 ? (
                <tr><td colSpan={7} className="py-8 text-center text-gray-500">No payables found</td></tr>
              ) : payables.map(p => {
                const overdue = p.status === 'outstanding' && isOverdue(p.dueDate)
                return (
                  <tr key={p.id} className={`border-b ${overdue ? 'bg-red-50' : 'hover:bg-gray-50'}`}>
                    <td className="py-2 px-3 text-sm font-medium">{p.supplierName}</td>
                    <td className="py-2 px-3 text-sm text-gray-500 capitalize">{p.sourceType.replace('_', ' ')}</td>
                    <td className="py-2 px-3 text-sm font-mono">{p.sourceNumber ?? p.sourceId.slice(0, 8)}</td>
                    <td className="py-2 px-3 text-sm text-right">{fmt(p.originalAmount)}</td>
                    <td className="py-2 px-3 text-sm text-right font-medium">{fmt(p.outstandingBalance)}</td>
                    <td className={`py-2 px-3 text-sm ${overdue ? 'text-red-700 font-medium' : ''}`}>{p.dueDate}</td>
                    <td className="py-2 px-3">
                      <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${
                        p.status === 'paid' ? 'bg-green-100 text-green-700'
                        : overdue ? 'bg-red-100 text-red-700'
                        : p.status === 'partial' ? 'bg-blue-100 text-blue-700'
                        : 'bg-yellow-100 text-yellow-700'
                      }`}>
                        {overdue && p.status === 'outstanding' ? 'overdue' : p.status}
                      </span>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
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

      {/* Record Payment modal */}
      {showPayment && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-2xl shadow-xl max-h-[90vh] overflow-y-auto">
            <h2 className="text-lg font-bold mb-4">Record Payment</h2>
            <form onSubmit={handleSubmit(onSubmitPayment)} className="space-y-4">
              <div>
                <label className="block text-sm font-medium mb-1">Supplier</label>
                <select
                  value={watchSupplierId}
                  onChange={e => onSupplierChange(e.target.value)}
                  className="w-full border rounded-lg px-3 py-2 text-sm"
                >
                  <option value="">— select —</option>
                  {suppliers.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
                </select>
                {errors.supplierId && <p className="text-xs text-red-500 mt-1">{errors.supplierId.message}</p>}
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium mb-1">Payment Date</label>
                  <input type="date" {...register('paymentDate')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                  {errors.paymentDate && <p className="text-xs text-red-500 mt-1">{errors.paymentDate.message}</p>}
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1">Method</label>
                  <select {...register('paymentMethod')} className="w-full border rounded-lg px-3 py-2 text-sm">
                    <option value="bank_transfer">Bank Transfer</option>
                    <option value="cheque">Cheque</option>
                    <option value="cash">Cash</option>
                    <option value="other">Other</option>
                  </select>
                </div>
              </div>

              {(paymentMethod === 'bank_transfer' || paymentMethod === 'cheque') && (
                <div>
                  <label className="block text-sm font-medium mb-1">Bank Account</label>
                  <select {...register('bankAccountId')} className="w-full border rounded-lg px-3 py-2 text-sm">
                    <option value="">— select account —</option>
                    {bankAccounts.map(a => <option key={a.id} value={a.id}>{a.accountName} — {a.bankName}</option>)}
                  </select>
                </div>
              )}

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium mb-1">Total Amount</label>
                  <input type="number" step="0.01" {...register('totalAmount')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="0.00" />
                  {errors.totalAmount && <p className="text-xs text-red-500 mt-1">{errors.totalAmount.message}</p>}
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1">Reference</label>
                  <input {...register('reference')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="Cheque / transfer ref" />
                </div>
              </div>

              {/* Allocations */}
              {openPayables.length > 0 && (
                <div>
                  <label className="block text-sm font-medium mb-2">Allocate to Invoices</label>
                  <div className="border rounded-lg overflow-hidden">
                    <table className="w-full text-sm">
                      <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
                        <tr>
                          <th className="py-1.5 px-3 text-left">Reference</th>
                          <th className="py-1.5 px-3 text-right">Outstanding</th>
                          <th className="py-1.5 px-3 text-right">Allocate</th>
                        </tr>
                      </thead>
                      <tbody>
                        {fields.map((f, i) => {
                          const p = openPayables[i]
                          if (!p) return null
                          return (
                            <tr key={f.id} className="border-t">
                              <td className="py-1.5 px-3 font-mono">{p.sourceNumber ?? p.sourceId.slice(0, 8)}</td>
                              <td className="py-1.5 px-3 text-right">{fmt(p.outstandingBalance)}</td>
                              <td className="py-1.5 px-3">
                                <input
                                  type="number"
                                  step="0.01"
                                  {...register(`allocations.${i}.allocatedAmount`)}
                                  className="w-28 border rounded px-2 py-1 text-right text-sm ml-auto block"
                                />
                              </td>
                            </tr>
                          )
                        })}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}

              <div>
                <label className="block text-sm font-medium mb-1">Notes</label>
                <textarea {...register('notes')} rows={2} className="w-full border rounded-lg px-3 py-2 text-sm" />
              </div>

              <div className="flex gap-3 pt-2">
                <button type="submit" disabled={recordPayment.isPending} className="flex-1 bg-amber-600 text-white rounded-lg py-2 font-medium hover:bg-amber-700 disabled:opacity-50">
                  {recordPayment.isPending ? 'Saving…' : 'Record Payment'}
                </button>
                <button type="button" onClick={() => { setShowPayment(false); reset(); setOpenPayables([]) }} className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50">
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
