import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useAllSuppliers } from '../../hooks/procurement'
import { useStores, useCreateGrn, useIssuedPOs, useItemSearch } from '../../hooks/inventory'
import { useDebounce } from '../../hooks/useDebounce'
import type { PODetail } from '../../types/procurement'
import apiClient from '../../api/client'

// ── Zod Schemas ───────────────────────────────────────────────────────────────

const lineSchema = z.object({
  poLineId: z.string(),
  itemId: z.string().min(1, 'Select an item'),
  itemName: z.string(),
  unitOfMeasure: z.string(),
  qtyReceived: z.string().min(1, 'Required'),
  unitCost: z.string().min(1, 'Required'),
  discrepancyNote: z.string(),
})

const schema = z.object({
  supplierId: z.string().min(1, 'Select a supplier'),
  storeId: z.string().min(1, 'Select a store'),
  receivedDate: z.string().min(1, 'Required'),
  poId: z.string(),
  notes: z.string(),
  lines: z.array(lineSchema).min(1, 'Add at least one line'),
})

type FormValues = z.infer<typeof schema>
type LineValues = z.infer<typeof lineSchema>

// ── Item Picker (for manual lines) ────────────────────────────────────────────

function ItemPicker({
  index,
  onSelect,
}: {
  index: number
  onSelect: (item: { id: string; name: string; unitOfMeasure: string }) => void
}) {
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const debouncedQuery = useDebounce(query, 300)
  const { data } = useItemSearch(debouncedQuery)

  return (
    <div className="relative">
      <input
        type="text"
        placeholder={`Line ${index + 1} — type item name…`}
        value={query}
        onChange={e => { setQuery(e.target.value); setOpen(true) }}
        onFocus={() => setOpen(true)}
        onBlur={() => setTimeout(() => setOpen(false), 150)}
        className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
      />
      {open && data && data.content.length > 0 && (
        <ul className="absolute z-20 mt-1 max-h-48 w-full overflow-auto rounded-lg border border-gray-200 bg-white shadow-lg">
          {data.content.map(item => (
            <li
              key={item.id}
              onMouseDown={() => {
                onSelect({ id: item.id, name: item.name, unitOfMeasure: item.unitOfMeasure })
                setQuery(item.name)
                setOpen(false)
              }}
              className="cursor-pointer px-3 py-2 text-sm hover:bg-amber-50"
            >
              <span className="font-medium">{item.name}</span>
              <span className="ml-2 text-xs text-gray-400">{item.code} · {item.unitOfMeasure}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

// ── Page ─────────────────────────────────────────────────────────────────────

export default function GrnCreatePage() {
  const navigate = useNavigate()
  const [linkPO, setLinkPO] = useState(false)
  const [loadingPO, setLoadingPO] = useState(false)

  const { data: suppliersPage } = useAllSuppliers()
  const { data: stores } = useStores()
  const createGrn = useCreateGrn()

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    control,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      supplierId: '',
      storeId: '',
      receivedDate: new Date().toISOString().split('T')[0],
      poId: '',
      notes: '',
      lines: [],
    },
  })

  const { fields, append, remove, replace } = useFieldArray({ control, name: 'lines' })

  const supplierId = watch('supplierId')
  const selectedPoId = watch('poId')

  const { data: issuedPOs } = useIssuedPOs(supplierId)

  // When PO is selected, load its lines
  useEffect(() => {
    if (!selectedPoId || !linkPO) return
    setLoadingPO(true)
    apiClient
      .get<PODetail>(`/procurement/purchase-orders/${selectedPoId}`)
      .then(r => {
        const po = r.data
        const grnLines: LineValues[] = po.lines.map(l => ({
          poLineId: l.id,
          itemId: l.itemId,
          itemName: `PO Line ${l.lineNumber}`,
          unitOfMeasure: l.unitOfMeasure,
          qtyReceived: String(Math.max(0, l.quantityOrdered - l.quantityReceived)),
          unitCost: String(l.unitPrice),
          discrepancyNote: '',
        }))
        replace(grnLines)
      })
      .finally(() => setLoadingPO(false))
  }, [selectedPoId, linkPO, replace])

  // Clear PO lines when PO linkage is toggled off
  useEffect(() => {
    if (!linkPO) {
      setValue('poId', '')
      replace([])
    }
  }, [linkPO, setValue, replace])

  function addManualLine() {
    append({
      poLineId: '',
      itemId: '',
      itemName: '',
      unitOfMeasure: '',
      qtyReceived: '',
      unitCost: '',
      discrepancyNote: '',
    })
  }

  function onSubmit(values: FormValues) {
    createGrn.mutate(
      {
        supplierId: values.supplierId,
        storeId: values.storeId,
        receivedDate: values.receivedDate,
        poId: values.poId || undefined,
        notes: values.notes || undefined,
        lines: values.lines.map(l => ({
          poLineId: l.poLineId || undefined,
          itemId: l.itemId,
          qtyReceived: Number(l.qtyReceived),
          unitCost: Number(l.unitCost),
          discrepancyNote: l.discrepancyNote || undefined,
        })),
      },
      {
        onSuccess: () => navigate('/inventory/grns'),
      },
    )
  }

  const suppliers = suppliersPage?.content ?? []

  return (
    <div className="mx-auto max-w-4xl">
      <div className="mb-6 flex items-center gap-3">
        <button
          onClick={() => navigate('/inventory/grns')}
          className="text-sm text-gray-500 hover:text-gray-700"
        >
          ← GRNs
        </button>
        <h1 className="text-2xl font-bold text-gray-900">New Goods Receipt Note</h1>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
        {/* Header */}
        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <h2 className="mb-4 text-sm font-bold uppercase tracking-wide text-gray-500">Header</h2>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700">Supplier *</label>
              <select
                {...register('supplierId')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
              >
                <option value="">— Select Supplier —</option>
                {suppliers.map(s => (
                  <option key={s.id} value={s.id}>{s.name}</option>
                ))}
              </select>
              {errors.supplierId && (
                <p className="mt-1 text-xs text-red-500">{errors.supplierId.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700">Receiving Store *</label>
              <select
                {...register('storeId')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
              >
                <option value="">— Select Store —</option>
                {stores?.map(s => (
                  <option key={s.id} value={s.id}>{s.name}</option>
                ))}
              </select>
              {errors.storeId && (
                <p className="mt-1 text-xs text-red-500">{errors.storeId.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700">Received Date *</label>
              <input
                type="date"
                {...register('receivedDate')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
              />
              {errors.receivedDate && (
                <p className="mt-1 text-xs text-red-500">{errors.receivedDate.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700">Notes</label>
              <input
                {...register('notes')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                placeholder="Optional remarks"
              />
            </div>
          </div>

          {/* PO Linkage */}
          <div className="mt-4 flex items-center gap-3">
            <input
              type="checkbox"
              id="linkPO"
              checked={linkPO}
              onChange={e => setLinkPO(e.target.checked)}
              className="h-4 w-4 rounded border-gray-300 accent-amber-700"
            />
            <label htmlFor="linkPO" className="text-sm font-medium text-gray-700">
              Link to Purchase Order
            </label>
          </div>

          {linkPO && (
            <div className="mt-3">
              <label className="mb-1 block text-xs font-semibold text-gray-700">Purchase Order</label>
              <select
                {...register('poId')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                disabled={!supplierId}
              >
                <option value="">— Select PO —</option>
                {(issuedPOs as { content?: Array<{ id: string; poNumber: string; totalAmount: number }> })?.content?.map(
                  (po: { id: string; poNumber: string; totalAmount: number }) => (
                    <option key={po.id} value={po.id}>
                      {po.poNumber} — LKR {po.totalAmount.toLocaleString()}
                    </option>
                  ),
                )}
              </select>
              {!supplierId && (
                <p className="mt-1 text-xs text-gray-400">Select a supplier first</p>
              )}
              {loadingPO && (
                <p className="mt-1 text-xs text-amber-600">Loading PO lines…</p>
              )}
            </div>
          )}
        </div>

        {/* Lines */}
        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-bold uppercase tracking-wide text-gray-500">
              Line Items {errors.lines && <span className="ml-2 text-red-500 text-xs normal-case font-normal">{errors.lines.message}</span>}
            </h2>
            {!linkPO && (
              <button
                type="button"
                onClick={addManualLine}
                className="rounded-lg border border-dashed border-amber-400 px-3 py-1.5 text-xs font-semibold text-amber-700 hover:bg-amber-50"
              >
                + Add Line
              </button>
            )}
          </div>

          {fields.length === 0 ? (
            <p className="py-6 text-center text-sm text-gray-400">
              {linkPO ? 'Select a PO above to auto-populate lines' : 'Click "+ Add Line" to add items'}
            </p>
          ) : (
            <div className="space-y-3">
              {fields.map((field, i) => (
                <div key={field.id} className="rounded-lg border border-gray-100 bg-gray-50 p-3">
                  <div className="mb-2 flex items-center justify-between">
                    <span className="text-xs font-semibold text-gray-500">Line {i + 1}</span>
                    {!linkPO && (
                      <button
                        type="button"
                        onClick={() => remove(i)}
                        className="text-xs text-red-400 hover:text-red-600"
                      >
                        Remove
                      </button>
                    )}
                  </div>

                  {linkPO ? (
                    <div className="grid grid-cols-4 gap-3">
                      <div className="col-span-2">
                        <p className="text-xs text-gray-500 mb-1">Item</p>
                        <p className="text-sm font-medium text-gray-700">
                          {field.itemName || `Item ID: ${field.itemId.slice(0, 8)}…`}
                        </p>
                        <p className="text-xs text-gray-400">{field.unitOfMeasure}</p>
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-semibold text-gray-700">Qty Received *</label>
                        <input
                          {...register(`lines.${i}.qtyReceived`)}
                          type="number"
                          min="0"
                          step="0.001"
                          className="w-full rounded-lg border border-gray-200 px-2 py-1.5 text-sm focus:border-amber-500 focus:outline-none"
                        />
                        {errors.lines?.[i]?.qtyReceived && (
                          <p className="mt-0.5 text-xs text-red-500">{errors.lines[i]?.qtyReceived?.message}</p>
                        )}
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-semibold text-gray-700">Unit Cost *</label>
                        <input
                          {...register(`lines.${i}.unitCost`)}
                          type="number"
                          min="0"
                          step="0.01"
                          className="w-full rounded-lg border border-gray-200 px-2 py-1.5 text-sm focus:border-amber-500 focus:outline-none"
                        />
                      </div>
                    </div>
                  ) : (
                    <div className="grid grid-cols-4 gap-3">
                      <div className="col-span-2">
                        <label className="mb-1 block text-xs font-semibold text-gray-700">Item *</label>
                        <ItemPicker
                          index={i}
                          onSelect={item => {
                            setValue(`lines.${i}.itemId`, item.id)
                            setValue(`lines.${i}.itemName`, item.name)
                            setValue(`lines.${i}.unitOfMeasure`, item.unitOfMeasure)
                          }}
                        />
                        {errors.lines?.[i]?.itemId && (
                          <p className="mt-0.5 text-xs text-red-500">{errors.lines[i]?.itemId?.message}</p>
                        )}
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-semibold text-gray-700">Qty Received *</label>
                        <input
                          {...register(`lines.${i}.qtyReceived`)}
                          type="number"
                          min="0"
                          step="0.001"
                          className="w-full rounded-lg border border-gray-200 px-2 py-1.5 text-sm focus:border-amber-500 focus:outline-none"
                        />
                        {errors.lines?.[i]?.qtyReceived && (
                          <p className="mt-0.5 text-xs text-red-500">{errors.lines[i]?.qtyReceived?.message}</p>
                        )}
                      </div>
                      <div>
                        <label className="mb-1 block text-xs font-semibold text-gray-700">Unit Cost (LKR) *</label>
                        <input
                          {...register(`lines.${i}.unitCost`)}
                          type="number"
                          min="0"
                          step="0.01"
                          className="w-full rounded-lg border border-gray-200 px-2 py-1.5 text-sm focus:border-amber-500 focus:outline-none"
                        />
                        {errors.lines?.[i]?.unitCost && (
                          <p className="mt-0.5 text-xs text-red-500">{errors.lines[i]?.unitCost?.message}</p>
                        )}
                      </div>
                    </div>
                  )}

                  <div className="mt-2">
                    <label className="mb-1 block text-xs text-gray-500">Discrepancy Note</label>
                    <input
                      {...register(`lines.${i}.discrepancyNote`)}
                      className="w-full rounded-lg border border-gray-200 px-2 py-1.5 text-xs focus:border-amber-500 focus:outline-none"
                      placeholder="Optional — note any quantity or condition discrepancy"
                    />
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Actions */}
        <div className="flex justify-end gap-3">
          <button
            type="button"
            onClick={() => navigate('/inventory/grns')}
            className="rounded-lg border border-gray-200 px-5 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={createGrn.isPending}
            className="rounded-lg bg-amber-700 px-5 py-2 text-sm font-semibold text-white hover:bg-amber-800 disabled:opacity-50"
          >
            {createGrn.isPending ? 'Saving…' : 'Save GRN (Draft)'}
          </button>
        </div>
      </form>
    </div>
  )
}
