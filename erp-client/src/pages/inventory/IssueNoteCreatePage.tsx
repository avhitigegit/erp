import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useStores, useCreateIssueNote, useItemSearch, useStockBalance } from '../../hooks/inventory'
import { useProjectSites } from '../../hooks/procurement'
import { useDebounce } from '../../hooks/useDebounce'

// ── Zod Schemas ───────────────────────────────────────────────────────────────

const lineSchema = z.object({
  itemId: z.string().min(1, 'Select an item'),
  itemName: z.string(),
  unitOfMeasure: z.string(),
  quantity: z.string().min(1, 'Required'),
  unitCost: z.string().min(1, 'Required'),
})

const schema = z.object({
  storeId: z.string().min(1, 'Select a store'),
  issuedToType: z.enum(['project_site', 'employee', 'vehicle', 'other']),
  issuedToId: z.string(),
  issuedToLabel: z.string().min(1, 'Required'),
  purpose: z.string().min(1, 'Required'),
  issuedDate: z.string().min(1, 'Required'),
  lines: z.array(lineSchema).min(1, 'Add at least one item'),
})

type FormValues = z.infer<typeof schema>

// ── Item Picker ───────────────────────────────────────────────────────────────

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

// ── Balance hint ──────────────────────────────────────────────────────────────

function BalanceHint({ storeId, itemId }: { storeId: string; itemId: string }) {
  const { data } = useStockBalance({ storeId, itemId }, !!storeId && !!itemId)
  const bal = data?.[0]
  if (!bal) return null
  return (
    <span className="ml-2 text-xs text-gray-400">
      (on hand: {bal.qtyOnHand} {bal.unitOfMeasure})
    </span>
  )
}

// ── Page ─────────────────────────────────────────────────────────────────────

export default function IssueNoteCreatePage() {
  const navigate = useNavigate()
  const { data: stores } = useStores()
  const { data: projectSites } = useProjectSites()
  const createIssueNote = useCreateIssueNote()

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
      storeId: '',
      issuedToType: 'project_site',
      issuedToId: '',
      issuedToLabel: '',
      purpose: '',
      issuedDate: new Date().toISOString().split('T')[0],
      lines: [],
    },
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'lines' })

  const storeId = watch('storeId')
  const issuedToType = watch('issuedToType')
  const lineItemIds = watch('lines').map(l => l.itemId)

  function addLine() {
    append({ itemId: '', itemName: '', unitOfMeasure: '', quantity: '', unitCost: '' })
  }

  function onSubmit(values: FormValues) {
    createIssueNote.mutate(
      {
        storeId: values.storeId,
        issuedToType: values.issuedToType,
        issuedToId: values.issuedToId || undefined,
        issuedToLabel: values.issuedToLabel,
        purpose: values.purpose,
        issuedDate: values.issuedDate,
        lines: values.lines.map(l => ({
          itemId: l.itemId,
          quantity: Number(l.quantity),
          unitCost: Number(l.unitCost),
        })),
      },
      { onSuccess: () => navigate('/inventory/issue-notes') },
    )
  }

  return (
    <div className="mx-auto max-w-4xl">
      <div className="mb-6 flex items-center gap-3">
        <button
          onClick={() => navigate('/inventory/issue-notes')}
          className="text-sm text-gray-500 hover:text-gray-700"
        >
          ← Issue Notes
        </button>
        <h1 className="text-2xl font-bold text-gray-900">New Issue Note</h1>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
        {/* Header */}
        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <h2 className="mb-4 text-sm font-bold uppercase tracking-wide text-gray-500">Issue Details</h2>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700">Issuing Store *</label>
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
              <label className="mb-1 block text-xs font-semibold text-gray-700">Issue Date *</label>
              <input
                type="date"
                {...register('issuedDate')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
              />
              {errors.issuedDate && (
                <p className="mt-1 text-xs text-red-500">{errors.issuedDate.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700">Issued To (Type) *</label>
              <select
                {...register('issuedToType')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
              >
                <option value="project_site">Project Site</option>
                <option value="employee">Employee</option>
                <option value="vehicle">Vehicle</option>
                <option value="other">Other</option>
              </select>
            </div>

            <div>
              {issuedToType === 'project_site' ? (
                <>
                  <label className="mb-1 block text-xs font-semibold text-gray-700">Project Site *</label>
                  <select
                    onChange={e => {
                      const opt = e.target.options[e.target.selectedIndex]
                      setValue('issuedToId', e.target.value)
                      setValue('issuedToLabel', opt.text)
                    }}
                    className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                  >
                    <option value="">— Select Site —</option>
                    {projectSites?.map(s => (
                      <option key={s.id} value={s.id}>{s.name}</option>
                    ))}
                  </select>
                </>
              ) : (
                <>
                  <label className="mb-1 block text-xs font-semibold text-gray-700">
                    {issuedToType === 'employee' ? 'Employee Name' : issuedToType === 'vehicle' ? 'Vehicle No.' : 'Issued To'} *
                  </label>
                  <input
                    {...register('issuedToLabel')}
                    className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                    placeholder="Enter name or identifier"
                  />
                </>
              )}
              {errors.issuedToLabel && (
                <p className="mt-1 text-xs text-red-500">{errors.issuedToLabel.message}</p>
              )}
            </div>

            <div className="col-span-2">
              <label className="mb-1 block text-xs font-semibold text-gray-700">Purpose *</label>
              <input
                {...register('purpose')}
                className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                placeholder="Reason for issue"
              />
              {errors.purpose && (
                <p className="mt-1 text-xs text-red-500">{errors.purpose.message}</p>
              )}
            </div>
          </div>
        </div>

        {/* Lines */}
        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-bold uppercase tracking-wide text-gray-500">
              Items{' '}
              {errors.lines && (
                <span className="ml-2 text-xs font-normal text-red-500 normal-case">
                  {errors.lines.message}
                </span>
              )}
            </h2>
            <button
              type="button"
              onClick={addLine}
              className="rounded-lg border border-dashed border-amber-400 px-3 py-1.5 text-xs font-semibold text-amber-700 hover:bg-amber-50"
            >
              + Add Item
            </button>
          </div>

          {fields.length === 0 ? (
            <p className="py-6 text-center text-sm text-gray-400">
              Click "+ Add Item" to add items to issue
            </p>
          ) : (
            <div className="space-y-3">
              {fields.map((field, i) => (
                <div key={field.id} className="rounded-lg border border-gray-100 bg-gray-50 p-3">
                  <div className="mb-2 flex items-center justify-between">
                    <span className="text-xs font-semibold text-gray-500">
                      Line {i + 1}
                      <BalanceHint storeId={storeId} itemId={lineItemIds[i] ?? ''} />
                    </span>
                    <button
                      type="button"
                      onClick={() => remove(i)}
                      className="text-xs text-red-400 hover:text-red-600"
                    >
                      Remove
                    </button>
                  </div>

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
                      <label className="mb-1 block text-xs font-semibold text-gray-700">Quantity *</label>
                      <input
                        {...register(`lines.${i}.quantity`)}
                        type="number"
                        min="0.001"
                        step="0.001"
                        className="w-full rounded-lg border border-gray-200 px-2 py-1.5 text-sm focus:border-amber-500 focus:outline-none"
                      />
                      {errors.lines?.[i]?.quantity && (
                        <p className="mt-0.5 text-xs text-red-500">{errors.lines[i]?.quantity?.message}</p>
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
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Actions */}
        <div className="flex justify-end gap-3">
          <button
            type="button"
            onClick={() => navigate('/inventory/issue-notes')}
            className="rounded-lg border border-gray-200 px-5 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={createIssueNote.isPending}
            className="rounded-lg bg-amber-700 px-5 py-2 text-sm font-semibold text-white hover:bg-amber-800 disabled:opacity-50"
          >
            {createIssueNote.isPending ? 'Saving…' : 'Save Issue Note (Draft)'}
          </button>
        </div>
      </form>
    </div>
  )
}
