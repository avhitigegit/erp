import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { usePODetail, useIssuePO, useCancelPO } from '../../hooks/procurement'

// ── Status helpers ────────────────────────────────────────────────────────────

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
      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${STATUS_COLORS[status] ?? 'bg-gray-100 text-gray-700'}`}
    >
      {status.replace(/_/g, ' ')}
    </span>
  )
}

// ── Cancel modal ──────────────────────────────────────────────────────────────

const cancelSchema = z.object({ reason: z.string().min(1, 'Reason is required') })
type CancelForm = z.infer<typeof cancelSchema>

function CancelModal({
  onConfirm,
  onClose,
  isPending,
}: {
  onConfirm: (reason: string) => void
  onClose: () => void
  isPending: boolean
}) {
  const { register, handleSubmit, formState: { errors } } = useForm<CancelForm>({
    resolver: zodResolver(cancelSchema),
  })
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-sm rounded-xl bg-white p-6 shadow-xl">
        <h3 className="mb-4 text-base font-semibold text-gray-900">Cancel Purchase Order</h3>
        <form onSubmit={handleSubmit(v => onConfirm(v.reason))} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-700">
              Reason <span className="text-red-500">*</span>
            </label>
            <textarea
              {...register('reason')}
              rows={3}
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              placeholder="Enter cancellation reason"
            />
            {errors.reason && (
              <p className="mt-1 text-xs text-red-500">{errors.reason.message}</p>
            )}
          </div>
          <div className="flex justify-end gap-3">
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
            >
              Back
            </button>
            <button
              type="submit"
              disabled={isPending}
              className="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700 disabled:opacity-50"
            >
              {isPending ? 'Cancelling...' : 'Cancel Order'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

// ── Page ──────────────────────────────────────────────────────────────────────

export default function PODetailPage() {
  const { id } = useParams<{ id: string }>()
  const [showCancelModal, setShowCancelModal] = useState(false)

  const { data: po, isLoading, error } = usePODetail(id ?? '')
  const issuePO = useIssuePO()
  const cancelPO = useCancelPO()

  if (isLoading) {
    return <div className="py-24 text-center text-gray-400">Loading...</div>
  }

  if (error || !po) {
    return <div className="py-24 text-center text-red-500">Failed to load purchase order</div>
  }

  const handleIssue = async () => {
    await issuePO.mutateAsync(po.id)
  }

  const handleCancel = async (reason: string) => {
    await cancelPO.mutateAsync({ id: po.id, reason })
    setShowCancelModal(false)
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-start justify-between">
        <div>
          <Link
            to="/procurement/purchase-orders"
            className="text-sm text-blue-600 hover:underline"
          >
            ← Purchase Orders
          </Link>
          <div className="mt-1 flex items-center gap-3">
            <h1 className="text-2xl font-bold text-gray-900">{po.poNumber}</h1>
            <StatusBadge status={po.status} />
          </div>
        </div>

        <div className="flex gap-2">
          {po.status === 'DRAFT' && (
            <button
              onClick={handleIssue}
              disabled={issuePO.isPending}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {issuePO.isPending ? 'Issuing...' : 'Issue PO'}
            </button>
          )}
          {(po.status === 'DRAFT' || po.status === 'ISSUED') && (
            <button
              onClick={() => setShowCancelModal(true)}
              className="rounded-lg border border-red-200 px-4 py-2 text-sm font-medium text-red-600 hover:bg-red-50"
            >
              Cancel
            </button>
          )}
          {po.requisitionId && (
            <Link
              to={`/procurement/requisitions/${po.requisitionId}`}
              className="rounded-lg border border-gray-200 px-4 py-2 text-sm font-medium text-gray-600 hover:bg-gray-50"
            >
              View PR
            </Link>
          )}
        </div>
      </div>

      {/* PO Info */}
      <div className="rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-gray-700">Order Details</h2>
        <dl className="grid grid-cols-2 gap-x-8 gap-y-3 text-sm sm:grid-cols-3">
          <div>
            <dt className="text-xs text-gray-500">Supplier</dt>
            <dd className="font-medium text-gray-900">{po.supplierName}</dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Order Date</dt>
            <dd className="font-medium text-gray-900">{po.orderDate}</dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Expected Delivery</dt>
            <dd className="font-medium text-gray-900">{po.expectedDeliveryDate ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Payment Type</dt>
            <dd className="font-medium capitalize text-gray-900">{po.paymentType}</dd>
          </div>
          {po.creditDays != null && (
            <div>
              <dt className="text-xs text-gray-500">Credit Days</dt>
              <dd className="font-medium text-gray-900">{po.creditDays}</dd>
            </div>
          )}
          <div>
            <dt className="text-xs text-gray-500">Type</dt>
            <dd className="font-medium text-gray-900">
              {po.isDirectPurchase ? 'Direct Purchase' : 'From Requisition'}
            </dd>
          </div>
          {po.notes && (
            <div className="col-span-2">
              <dt className="text-xs text-gray-500">Notes</dt>
              <dd className="font-medium text-gray-900">{po.notes}</dd>
            </div>
          )}
        </dl>
      </div>

      {/* Lines */}
      <div className="rounded-xl border border-gray-200 bg-white">
        <div className="border-b border-gray-100 px-5 py-4">
          <h2 className="text-sm font-semibold text-gray-700">Order Lines</h2>
        </div>
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-gray-50 bg-gray-50 text-left">
              <th className="px-5 py-3 text-xs font-medium text-gray-500">#</th>
              <th className="px-5 py-3 text-xs font-medium text-gray-500">Item ID</th>
              <th className="px-5 py-3 text-xs font-medium text-gray-500">UOM</th>
              <th className="px-5 py-3 text-right text-xs font-medium text-gray-500">Ordered</th>
              <th className="px-5 py-3 text-right text-xs font-medium text-gray-500">Received</th>
              <th className="px-5 py-3 text-right text-xs font-medium text-gray-500">Unit Price</th>
              <th className="px-5 py-3 text-right text-xs font-medium text-gray-500">Line Total</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {po.lines.map(line => (
              <tr key={line.id}>
                <td className="px-5 py-3 text-gray-400">{line.lineNumber}</td>
                <td className="px-5 py-3 font-mono text-xs text-gray-600">{line.itemId}</td>
                <td className="px-5 py-3 text-gray-600">{line.unitOfMeasure}</td>
                <td className="px-5 py-3 text-right tabular-nums text-gray-900">
                  {line.quantityOrdered}
                </td>
                <td className="px-5 py-3 text-right tabular-nums text-gray-500">
                  {line.quantityReceived}
                </td>
                <td className="px-5 py-3 text-right tabular-nums text-gray-900">
                  {line.unitPrice.toLocaleString(undefined, { minimumFractionDigits: 2 })}
                </td>
                <td className="px-5 py-3 text-right tabular-nums font-medium text-gray-900">
                  {line.lineTotal.toLocaleString(undefined, { minimumFractionDigits: 2 })}
                </td>
              </tr>
            ))}
          </tbody>
          <tfoot>
            <tr className="border-t border-gray-200 bg-gray-50">
              <td colSpan={6} className="px-5 py-3 text-right text-sm font-semibold text-gray-700">
                Total
              </td>
              <td className="px-5 py-3 text-right tabular-nums text-sm font-bold text-gray-900">
                {po.totalAmount.toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </td>
            </tr>
          </tfoot>
        </table>
      </div>

      {/* Cancel Modal */}
      {showCancelModal && (
        <CancelModal
          onConfirm={handleCancel}
          onClose={() => setShowCancelModal(false)}
          isPending={cancelPO.isPending}
        />
      )}
    </div>
  )
}
