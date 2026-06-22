import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import type { PettyCashFloat, PettyCashVoucher } from '../../types/finance'
import {
  useFloats,
  useFloatVouchers,
  useCreateVoucher,
  useVoidVoucher,
  useRequestReplenishment,
  useExpenseCategories,
} from '../../hooks/finance'
import { useProjectSites } from '../../hooks/procurement'

const voucherSchema = z.object({
  voucherDate: z.string().min(1, 'Required'),
  payee: z.string().min(1, 'Required'),
  categoryId: z.string(),
  projectSiteId: z.string(),
  amount: z.string().min(1, 'Required'),
  description: z.string().min(1, 'Required'),
})
type VoucherForm = z.infer<typeof voucherSchema>

function today() {
  return new Date().toISOString().slice(0, 10)
}

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2 })
}

function FloatCard({ f, selected, onClick }: { f: PettyCashFloat; selected: boolean; onClick: () => void }) {
  const pct = f.floatLimit > 0 ? (f.currentBalance / f.floatLimit) * 100 : 0
  const barColor = pct > 60 ? 'bg-green-500' : pct > 20 ? 'bg-amber-500' : 'bg-red-500'
  return (
    <button
      onClick={onClick}
      className={`w-full text-left p-4 rounded-xl border-2 transition-all ${selected ? 'border-amber-600 bg-amber-50' : 'border-gray-200 bg-white hover:border-amber-300'}`}
    >
      <div className="flex justify-between items-start mb-2">
        <span className="font-semibold text-gray-800">{f.custodianName}</span>
        <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${f.status === 'active' ? 'bg-green-100 text-green-700' : 'bg-gray-100 text-gray-600'}`}>
          {f.status}
        </span>
      </div>
      <div className="text-2xl font-bold text-gray-900 mb-1">LKR {fmt(f.currentBalance)}</div>
      <div className="text-xs text-gray-500 mb-2">Limit: LKR {fmt(f.floatLimit)}</div>
      <div className="h-2 bg-gray-200 rounded-full overflow-hidden">
        <div className={`h-full rounded-full transition-all ${barColor}`} style={{ width: `${Math.min(pct, 100)}%` }} />
      </div>
      <div className="text-xs text-gray-500 mt-1">{pct.toFixed(0)}% remaining</div>
    </button>
  )
}

const STATUS_BADGE: Record<string, string> = {
  pending_approval: 'bg-yellow-100 text-yellow-700',
  approved: 'bg-green-100 text-green-700',
  voided: 'bg-gray-100 text-gray-500',
  rejected: 'bg-red-100 text-red-700',
}

function VoucherRow({ v, onVoid }: { v: PettyCashVoucher; onVoid: () => void }) {
  return (
    <tr className="border-b hover:bg-gray-50">
      <td className="py-2 px-3 text-sm font-mono">{v.voucherNumber}</td>
      <td className="py-2 px-3 text-sm">{v.voucherDate}</td>
      <td className="py-2 px-3 text-sm">{v.payee}</td>
      <td className="py-2 px-3 text-sm text-gray-600">{v.categoryName ?? '—'}</td>
      <td className="py-2 px-3 text-sm text-right font-medium">{fmt(v.amount)}</td>
      <td className="py-2 px-3 text-sm">{v.description}</td>
      <td className="py-2 px-3">
        <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${STATUS_BADGE[v.status] ?? 'bg-gray-100 text-gray-600'}`}>
          {v.status.replace('_', ' ')}
        </span>
      </td>
      <td className="py-2 px-3">
        {v.status === 'approved' && (
          <button onClick={onVoid} className="text-xs text-red-600 hover:underline">Void</button>
        )}
      </td>
    </tr>
  )
}

export default function PettyCashPage() {
  const [selectedFloatId, setSelectedFloatId] = useState('')
  const [showNewVoucher, setShowNewVoucher] = useState(false)
  const [voidTarget, setVoidTarget] = useState<string | null>(null)
  const [voidReason, setVoidReason] = useState('')

  const { data: floats = [], isLoading: loadingFloats } = useFloats()
  const { data: vouchers = [], isLoading: loadingVouchers } = useFloatVouchers(selectedFloatId)
  const { data: categories = [] } = useExpenseCategories()
  const { data: sites = [] } = useProjectSites()
  const createVoucher = useCreateVoucher()
  const voidVoucher = useVoidVoucher()
  const requestReplenishment = useRequestReplenishment()

  const selectedFloat = floats.find(f => f.id === selectedFloatId)

  const { register, handleSubmit, reset, formState: { errors } } = useForm<VoucherForm>({
    resolver: zodResolver(voucherSchema),
    defaultValues: {
      voucherDate: today(),
      payee: '',
      categoryId: '',
      projectSiteId: '',
      amount: '',
      description: '',
    },
  })

  function onSubmitVoucher(values: VoucherForm) {
    createVoucher.mutate({
      floatId: selectedFloatId,
      data: {
        voucherDate: values.voucherDate,
        payee: values.payee,
        categoryId: values.categoryId || undefined,
        projectSiteId: values.projectSiteId || undefined,
        amount: Number(values.amount),
        description: values.description,
      },
    }, {
      onSuccess: () => {
        setShowNewVoucher(false)
        reset()
      },
    })
  }

  function handleVoid() {
    if (!voidTarget || !voidReason.trim()) return
    voidVoucher.mutate({ id: voidTarget, reason: voidReason }, {
      onSuccess: () => {
        setVoidTarget(null)
        setVoidReason('')
      },
    })
  }

  const pct = selectedFloat && selectedFloat.floatLimit > 0
    ? (selectedFloat.currentBalance / selectedFloat.floatLimit) * 100
    : 100
  const showReplenish = selectedFloat && pct < 20

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Petty Cash</h1>

      {loadingFloats ? (
        <div className="text-gray-500">Loading floats…</div>
      ) : floats.length === 0 ? (
        <div className="text-gray-500">No petty cash floats found.</div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 mb-8">
          {floats.map(f => (
            <FloatCard key={f.id} f={f} selected={selectedFloatId === f.id} onClick={() => setSelectedFloatId(f.id)} />
          ))}
        </div>
      )}

      {selectedFloat && (
        <div className="bg-white rounded-xl border border-gray-200">
          <div className="flex items-center justify-between p-4 border-b">
            <div>
              <span className="font-semibold text-gray-800">{selectedFloat.custodianName} — Vouchers</span>
              {showReplenish && (
                <span className="ml-3 text-xs text-red-600 font-medium">Balance below 20%</span>
              )}
            </div>
            <div className="flex gap-2">
              {showReplenish && (
                <button
                  onClick={() => requestReplenishment.mutate(selectedFloat.id)}
                  disabled={requestReplenishment.isPending}
                  className="text-sm px-3 py-1.5 border border-amber-600 text-amber-700 rounded-lg hover:bg-amber-50 disabled:opacity-50"
                >
                  Request Replenishment
                </button>
              )}
              <button
                onClick={() => setShowNewVoucher(true)}
                className="text-sm px-3 py-1.5 bg-amber-600 text-white rounded-lg hover:bg-amber-700"
              >
                + New Voucher
              </button>
            </div>
          </div>

          {loadingVouchers ? (
            <div className="p-6 text-gray-500">Loading vouchers…</div>
          ) : vouchers.length === 0 ? (
            <div className="p-6 text-gray-500">No vouchers for this float.</div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
                  <tr>
                    <th className="py-2 px-3 text-left">Number</th>
                    <th className="py-2 px-3 text-left">Date</th>
                    <th className="py-2 px-3 text-left">Payee</th>
                    <th className="py-2 px-3 text-left">Category</th>
                    <th className="py-2 px-3 text-right">Amount</th>
                    <th className="py-2 px-3 text-left">Description</th>
                    <th className="py-2 px-3 text-left">Status</th>
                    <th className="py-2 px-3" />
                  </tr>
                </thead>
                <tbody>
                  {vouchers.map(v => (
                    <VoucherRow key={v.id} v={v} onVoid={() => setVoidTarget(v.id)} />
                  ))}
                </tbody>
                <tfoot className="bg-gray-50 text-sm font-semibold">
                  <tr>
                    <td colSpan={4} className="py-2 px-3 text-right">Total (approved):</td>
                    <td className="py-2 px-3 text-right">
                      {fmt(vouchers.filter(v => v.status === 'approved').reduce((s, v) => s + v.amount, 0))}
                    </td>
                    <td colSpan={3} />
                  </tr>
                </tfoot>
              </table>
            </div>
          )}
        </div>
      )}

      {/* New Voucher modal */}
      {showNewVoucher && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-lg shadow-xl">
            <h2 className="text-lg font-bold mb-4">New Petty Cash Voucher</h2>
            <form onSubmit={handleSubmit(onSubmitVoucher)} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium mb-1">Date</label>
                  <input type="date" {...register('voucherDate')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                  {errors.voucherDate && <p className="text-xs text-red-500 mt-1">{errors.voucherDate.message}</p>}
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1">Amount (LKR)</label>
                  <input type="number" step="0.01" {...register('amount')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="0.00" />
                  {errors.amount && <p className="text-xs text-red-500 mt-1">{errors.amount.message}</p>}
                </div>
              </div>

              <div>
                <label className="block text-sm font-medium mb-1">Payee</label>
                <input {...register('payee')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="Paid to…" />
                {errors.payee && <p className="text-xs text-red-500 mt-1">{errors.payee.message}</p>}
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium mb-1">Category</label>
                  <select {...register('categoryId')} className="w-full border rounded-lg px-3 py-2 text-sm">
                    <option value="">— none —</option>
                    {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                  </select>
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1">Project Site</label>
                  <select {...register('projectSiteId')} className="w-full border rounded-lg px-3 py-2 text-sm">
                    <option value="">— none —</option>
                    {sites.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-sm font-medium mb-1">Description</label>
                <textarea {...register('description')} rows={2} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="Purpose / details…" />
                {errors.description && <p className="text-xs text-red-500 mt-1">{errors.description.message}</p>}
              </div>

              <div className="flex gap-3 pt-2">
                <button type="submit" disabled={createVoucher.isPending} className="flex-1 bg-amber-600 text-white rounded-lg py-2 font-medium hover:bg-amber-700 disabled:opacity-50">
                  {createVoucher.isPending ? 'Submitting…' : 'Submit for Approval'}
                </button>
                <button type="button" onClick={() => { setShowNewVoucher(false); reset() }} className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50">
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Void confirmation */}
      {voidTarget && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-sm shadow-xl">
            <h2 className="text-lg font-bold mb-3">Void Voucher</h2>
            <p className="text-sm text-gray-600 mb-4">Please provide a reason for voiding this voucher.</p>
            <textarea
              value={voidReason}
              onChange={e => setVoidReason(e.target.value)}
              rows={3}
              className="w-full border rounded-lg px-3 py-2 text-sm mb-4"
              placeholder="Reason for void…"
            />
            <div className="flex gap-3">
              <button
                onClick={handleVoid}
                disabled={!voidReason.trim() || voidVoucher.isPending}
                className="flex-1 bg-red-600 text-white rounded-lg py-2 font-medium hover:bg-red-700 disabled:opacity-50"
              >
                Void Voucher
              </button>
              <button onClick={() => { setVoidTarget(null); setVoidReason('') }} className="flex-1 border rounded-lg py-2 hover:bg-gray-50">
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
