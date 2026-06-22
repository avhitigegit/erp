import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  usePRDetail,
  useSubmitPR,
  useCancelPR,
  useQuotationComparison,
  useAddQuotation,
  useSelectQuotation,
  useCreatePOFromQuotation,
  useAllSuppliers,
} from '../../hooks/procurement'

// ── Status helpers ────────────────────────────────────────────────────────────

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
        <h3 className="mb-4 text-base font-semibold text-gray-900">Cancel Requisition</h3>
        <form
          onSubmit={handleSubmit(v => onConfirm(v.reason))}
          className="space-y-4"
        >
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
              {isPending ? 'Cancelling...' : 'Cancel Requisition'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

// ── Add Quotation modal ───────────────────────────────────────────────────────

const quotationLineSchema = z.object({
  prLineId: z.string(),
  unitPrice: z.string().min(1, 'Required'),
  remarks: z.string(),
})

const quotationSchema = z.object({
  supplierId: z.string().min(1, 'Select a supplier'),
  quoteDate: z.string().min(1, 'Required'),
  validityDate: z.string(),
  paymentTerms: z.enum(['cash', 'credit']),
  creditDays: z.string(),
  notes: z.string(),
  lines: z.array(quotationLineSchema),
})

type QuotationForm = z.infer<typeof quotationSchema>

function AddQuotationModal({
  prId,
  prLines,
  onClose,
}: {
  prId: string
  prLines: Array<{ id: string; lineNumber: number; unitOfMeasure: string; quantity: number }>
  onClose: () => void
}) {
  const { data: suppliersPage } = useAllSuppliers()
  const addQuotation = useAddQuotation()

  const { register, handleSubmit, control, formState: { errors } } = useForm<QuotationForm>({
    resolver: zodResolver(quotationSchema),
    defaultValues: {
      supplierId: '',
      quoteDate: new Date().toISOString().split('T')[0],
      validityDate: '',
      paymentTerms: 'cash',
      creditDays: '',
      notes: '',
      lines: prLines.map(l => ({ prLineId: l.id, unitPrice: '', remarks: '' })),
    },
  })

  const { fields } = useFieldArray({ control, name: 'lines' })

  const onSubmit = async (values: QuotationForm) => {
    try {
      await addQuotation.mutateAsync({
        requisitionId: prId,
        data: {
          supplierId: values.supplierId,
          quoteDate: values.quoteDate,
          validityDate: values.validityDate || undefined,
          paymentTerms: values.paymentTerms,
          creditDays: values.creditDays ? parseInt(values.creditDays) : undefined,
          notes: values.notes || undefined,
          lines: values.lines.map(l => ({
            prLineId: l.prLineId,
            unitPrice: parseFloat(l.unitPrice),
            remarks: l.remarks || undefined,
          })),
        },
      })
      onClose()
    } catch {
      // error handled by mutation onError toast
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
        <h3 className="mb-5 text-base font-semibold text-gray-900">Add Supplier Quotation</h3>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          {/* Supplier + dates */}
          <div className="grid grid-cols-2 gap-4">
            <div className="col-span-2">
              <label className="mb-1 block text-xs font-medium text-gray-700">
                Supplier <span className="text-red-500">*</span>
              </label>
              <select
                {...register('supplierId')}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              >
                <option value="">— Select supplier —</option>
                {suppliersPage?.content.map(s => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
              {errors.supplierId && (
                <p className="mt-1 text-xs text-red-500">{errors.supplierId.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">
                Quote Date <span className="text-red-500">*</span>
              </label>
              <input
                {...register('quoteDate')}
                type="date"
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">Validity Date</label>
              <input
                {...register('validityDate')}
                type="date"
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">Payment Terms</label>
              <select
                {...register('paymentTerms')}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              >
                <option value="cash">Cash</option>
                <option value="credit">Credit</option>
              </select>
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">Credit Days</label>
              <input
                {...register('creditDays')}
                type="number"
                min="0"
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-gray-700">Notes</label>
            <textarea
              {...register('notes')}
              rows={2}
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
          </div>

          {/* Lines */}
          <div>
            <h4 className="mb-2 text-xs font-semibold text-gray-600">Quoted Prices per Line</h4>
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-gray-100 text-left">
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Line #</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">UOM</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Qty</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Unit Price *</th>
                  <th className="pb-2 text-xs font-medium text-gray-500">Remarks</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {fields.map((field, i) => (
                  <tr key={field.id}>
                    <td className="py-2 pr-3 text-gray-500">{prLines[i]?.lineNumber}</td>
                    <td className="py-2 pr-3 text-gray-500">{prLines[i]?.unitOfMeasure}</td>
                    <td className="py-2 pr-3 text-gray-500">{prLines[i]?.quantity}</td>
                    <td className="py-2 pr-3">
                      <input
                        {...register(`lines.${i}.unitPrice`)}
                        type="number"
                        step="0.01"
                        min="0"
                        className="w-28 rounded border border-gray-300 px-2 py-1.5 text-sm focus:border-blue-500 focus:outline-none"
                      />
                      {errors.lines?.[i]?.unitPrice && (
                        <p className="mt-0.5 text-xs text-red-500">Required</p>
                      )}
                    </td>
                    <td className="py-2">
                      <input
                        {...register(`lines.${i}.remarks`)}
                        className="w-full rounded border border-gray-300 px-2 py-1.5 text-sm focus:border-blue-500 focus:outline-none"
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={addQuotation.isPending}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {addQuotation.isPending ? 'Saving...' : 'Save Quotation'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

// ── Create PO modal ───────────────────────────────────────────────────────────

const poSchema = z.object({
  expectedDeliveryDate: z.string(),
  notes: z.string(),
})
type POForm = z.infer<typeof poSchema>

function CreatePOModal({
  requisitionId,
  onClose,
}: {
  requisitionId: string
  onClose: () => void
}) {
  const navigate = useNavigate()
  const createPO = useCreatePOFromQuotation()
  const { register, handleSubmit } = useForm<POForm>({
    defaultValues: { expectedDeliveryDate: '', notes: '' },
  })

  const onSubmit = async (values: POForm) => {
    try {
      const po = await createPO.mutateAsync({
        requisitionId,
        expectedDeliveryDate: values.expectedDeliveryDate || undefined,
        notes: values.notes || undefined,
      })
      navigate(`/procurement/purchase-orders/${po.id}`)
    } catch {
      // error handled by mutation onError toast
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-sm rounded-xl bg-white p-6 shadow-xl">
        <h3 className="mb-4 text-base font-semibold text-gray-900">Create Purchase Order</h3>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-700">
              Expected Delivery Date
            </label>
            <input
              {...register('expectedDeliveryDate')}
              type="date"
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-700">Notes</label>
            <textarea
              {...register('notes')}
              rows={2}
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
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
              disabled={createPO.isPending}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {createPO.isPending ? 'Creating...' : 'Create PO'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

// ── Page ──────────────────────────────────────────────────────────────────────

export default function PRDetailPage() {
  const { id } = useParams<{ id: string }>()
  const [showCancelModal, setShowCancelModal] = useState(false)
  const [showAddQuotation, setShowAddQuotation] = useState(false)
  const [showCreatePO, setShowCreatePO] = useState(false)
  const [selectingQuotationId, setSelectingQuotationId] = useState<string | null>(null)
  const [justification, setJustification] = useState('')

  const { data: pr, isLoading, error } = usePRDetail(id ?? '')
  const submitPR = useSubmitPR()
  const cancelPR = useCancelPR()
  const selectQuotation = useSelectQuotation()

  const canShowComparison =
    pr?.status === 'APPROVED' || pr?.status === 'QUOTED' || pr?.status === 'PO_ISSUED'

  const { data: comparison } = useQuotationComparison(id ?? '', !!id && canShowComparison)

  if (isLoading) {
    return (
      <div className="py-24 text-center text-gray-400">
        Loading...
      </div>
    )
  }

  if (error || !pr) {
    return (
      <div className="py-24 text-center text-red-500">
        Failed to load requisition
      </div>
    )
  }

  const handleSubmit = async () => {
    await submitPR.mutateAsync(pr.id)
  }

  const handleCancel = async (reason: string) => {
    await cancelPR.mutateAsync({ id: pr.id, reason })
    setShowCancelModal(false)
  }

  const handleSelectQuotation = async () => {
    if (!selectingQuotationId) return
    await selectQuotation.mutateAsync({
      requisitionId: pr.id,
      quotationId: selectingQuotationId,
      justification: justification || undefined,
    })
    setSelectingQuotationId(null)
    setJustification('')
  }

  return (
    <div className="space-y-6">
      {/* Breadcrumb + header */}
      <div className="flex items-start justify-between">
        <div>
          <Link to="/procurement/requisitions" className="text-sm text-blue-600 hover:underline">
            ← Requisitions
          </Link>
          <div className="mt-1 flex items-center gap-3">
            <h1 className="text-2xl font-bold text-gray-900">{pr.prNumber}</h1>
            <StatusBadge status={pr.status} />
          </div>
        </div>

        {/* Action buttons */}
        <div className="flex gap-2">
          {pr.status === 'DRAFT' && (
            <button
              onClick={handleSubmit}
              disabled={submitPR.isPending}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {submitPR.isPending ? 'Submitting...' : 'Submit for Approval'}
            </button>
          )}
          {pr.status === 'APPROVED' && (
            <button
              onClick={() => setShowAddQuotation(true)}
              className="rounded-lg border border-blue-300 px-4 py-2 text-sm font-medium text-blue-600 hover:bg-blue-50"
            >
              Add Quotation
            </button>
          )}
          {(pr.status === 'APPROVED' || pr.status === 'QUOTED') && (
            <button
              onClick={() => setShowCreatePO(true)}
              className="rounded-lg bg-green-600 px-4 py-2 text-sm font-medium text-white hover:bg-green-700"
            >
              Create PO
            </button>
          )}
          {(pr.status === 'DRAFT' || pr.status === 'SUBMITTED' || pr.status === 'APPROVED') && (
            <button
              onClick={() => setShowCancelModal(true)}
              className="rounded-lg border border-red-200 px-4 py-2 text-sm font-medium text-red-600 hover:bg-red-50"
            >
              Cancel
            </button>
          )}
        </div>
      </div>

      {/* PR Info */}
      <div className="rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-gray-700">Requisition Details</h2>
        <dl className="grid grid-cols-2 gap-x-8 gap-y-3 text-sm sm:grid-cols-3">
          <div>
            <dt className="text-xs text-gray-500">Purpose</dt>
            <dd className="font-medium text-gray-900">{pr.purpose}</dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Needed By</dt>
            <dd className="font-medium text-gray-900">{pr.neededBy}</dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Project Site</dt>
            <dd className="font-medium text-gray-900">{pr.projectSiteId ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Created</dt>
            <dd className="font-medium text-gray-900">
              {new Date(pr.createdAt).toLocaleDateString()}
            </dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">Last Updated</dt>
            <dd className="font-medium text-gray-900">
              {new Date(pr.updatedAt).toLocaleDateString()}
            </dd>
          </div>
          {pr.notes && (
            <div className="col-span-2">
              <dt className="text-xs text-gray-500">Notes</dt>
              <dd className="font-medium text-gray-900">{pr.notes}</dd>
            </div>
          )}
        </dl>
      </div>

      {/* Lines */}
      <div className="rounded-xl border border-gray-200 bg-white">
        <div className="border-b border-gray-100 px-5 py-4">
          <h2 className="text-sm font-semibold text-gray-700">Line Items</h2>
        </div>
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-gray-50 bg-gray-50 text-left">
              <th className="px-5 py-3 text-xs font-medium text-gray-500">#</th>
              <th className="px-5 py-3 text-xs font-medium text-gray-500">Item ID</th>
              <th className="px-5 py-3 text-xs font-medium text-gray-500">UOM</th>
              <th className="px-5 py-3 text-right text-xs font-medium text-gray-500">Qty</th>
              <th className="px-5 py-3 text-right text-xs font-medium text-gray-500">Est. Price</th>
              <th className="px-5 py-3 text-xs font-medium text-gray-500">Notes</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {pr.lines.map(line => (
              <tr key={line.id}>
                <td className="px-5 py-3 text-gray-400">{line.lineNumber}</td>
                <td className="px-5 py-3 font-mono text-xs text-gray-600">{line.itemId}</td>
                <td className="px-5 py-3 text-gray-600">{line.unitOfMeasure}</td>
                <td className="px-5 py-3 text-right tabular-nums text-gray-900">{line.quantity}</td>
                <td className="px-5 py-3 text-right tabular-nums text-gray-900">
                  {line.estimatedUnitPrice != null
                    ? line.estimatedUnitPrice.toLocaleString(undefined, {
                        minimumFractionDigits: 2,
                      })
                    : '—'}
                </td>
                <td className="px-5 py-3 text-gray-500">{line.notes ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Quotation Comparison */}
      {canShowComparison && comparison && comparison.lines.length > 0 && (
        <div className="rounded-xl border border-gray-200 bg-white">
          <div className="border-b border-gray-100 px-5 py-4">
            <h2 className="text-sm font-semibold text-gray-700">Quotation Comparison</h2>
          </div>

          {comparison.lines.map(line => (
            <div key={line.prLineId} className="border-b border-gray-50 px-5 py-4 last:border-0">
              <p className="mb-3 text-xs font-semibold text-gray-600">
                {line.itemName} &mdash; {line.uom} &times; {line.requiredQty}
              </p>
              <table className="w-full text-sm">
                <thead>
                  <tr className="text-left">
                    <th className="pb-1 pr-4 text-xs font-medium text-gray-500">Supplier</th>
                    <th className="pb-1 pr-4 text-right text-xs font-medium text-gray-500">
                      Unit Price
                    </th>
                    <th className="pb-1 pr-4 text-xs font-medium text-gray-500">Payment</th>
                    <th className="pb-1 text-xs font-medium text-gray-500"></th>
                  </tr>
                </thead>
                <tbody>
                  {line.quotations.map(q => (
                    <tr key={q.quotationId} className={q.isLowest ? 'bg-green-50' : ''}>
                      <td className="py-1.5 pr-4 font-medium text-gray-900">
                        {q.supplierName}
                        {q.isLowest && (
                          <span className="ml-2 rounded bg-green-100 px-1.5 py-0.5 text-xs text-green-700">
                            Lowest
                          </span>
                        )}
                      </td>
                      <td className="py-1.5 pr-4 text-right tabular-nums text-gray-900">
                        {q.unitPrice.toLocaleString(undefined, { minimumFractionDigits: 2 })}
                      </td>
                      <td className="py-1.5 pr-4 capitalize text-gray-500">
                        {q.paymentTerms}
                        {q.creditDays ? ` (${q.creditDays}d)` : ''}
                      </td>
                      <td className="py-1.5">
                        {pr.status === 'APPROVED' && (
                          <button
                            onClick={() => setSelectingQuotationId(q.quotationId)}
                            className="text-xs font-medium text-blue-600 hover:text-blue-800"
                          >
                            Select
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ))}
        </div>
      )}

      {/* Modals */}
      {showCancelModal && (
        <CancelModal
          onConfirm={handleCancel}
          onClose={() => setShowCancelModal(false)}
          isPending={cancelPR.isPending}
        />
      )}

      {showAddQuotation && (
        <AddQuotationModal
          prId={pr.id}
          prLines={pr.lines}
          onClose={() => setShowAddQuotation(false)}
        />
      )}

      {showCreatePO && (
        <CreatePOModal requisitionId={pr.id} onClose={() => setShowCreatePO(false)} />
      )}

      {/* Select Quotation inline modal */}
      {selectingQuotationId && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="w-full max-w-sm rounded-xl bg-white p-6 shadow-xl">
            <h3 className="mb-4 text-base font-semibold text-gray-900">Select Quotation</h3>
            <div className="mb-4">
              <label className="mb-1 block text-xs font-medium text-gray-700">
                Justification (optional)
              </label>
              <textarea
                value={justification}
                onChange={e => setJustification(e.target.value)}
                rows={3}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                placeholder="Reason for selection..."
              />
            </div>
            <div className="flex justify-end gap-3">
              <button
                onClick={() => {
                  setSelectingQuotationId(null)
                  setJustification('')
                }}
                className="rounded-lg px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
              >
                Back
              </button>
              <button
                onClick={handleSelectQuotation}
                disabled={selectQuotation.isPending}
                className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
              >
                {selectQuotation.isPending ? 'Selecting...' : 'Confirm Selection'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
