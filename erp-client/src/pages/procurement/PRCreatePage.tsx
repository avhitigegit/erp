import { useRef, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useCreatePR, useProjectSites, useItemSearch } from '../../hooks/procurement'
import { useDebounce } from '../../hooks/useDebounce'
import type { Item } from '../../types/procurement'

// ── Schemas ───────────────────────────────────────────────────────────────────

const lineSchema = z.object({
  itemId: z.string().min(1, 'Select an item'),
  itemName: z.string().min(1, 'Select an item'),
  unitOfMeasure: z.string().min(1, 'Required'),
  quantity: z.string().min(1, 'Required'),
  estimatedUnitPrice: z.string(),
  notes: z.string(),
})

const schema = z.object({
  projectSiteId: z.string(),
  neededBy: z.string().min(1, 'Required'),
  purpose: z.string().min(1, 'Required'),
  notes: z.string(),
  lines: z.array(lineSchema).min(1, 'Add at least one line item'),
})

type FormValues = z.infer<typeof schema>

// ── ItemPicker autocomplete ───────────────────────────────────────────────────

function ItemPicker({
  initialName,
  onSelect,
  hasError,
}: {
  initialName: string
  onSelect: (item: Item) => void
  hasError: boolean
}) {
  const [query, setQuery] = useState(initialName)
  const [open, setOpen] = useState(false)
  const debouncedQuery = useDebounce(query, 300)
  const { data } = useItemSearch(debouncedQuery)
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    setQuery(initialName)
  }, [initialName])

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false)
      }
    }
    document.addEventListener('mousedown', handler)
    return () => document.removeEventListener('mousedown', handler)
  }, [])

  return (
    <div ref={containerRef} className="relative">
      <input
        type="text"
        value={query}
        onChange={e => {
          setQuery(e.target.value)
          setOpen(true)
        }}
        onFocus={() => setOpen(true)}
        placeholder="Search items..."
        className={`w-full rounded border px-2 py-1.5 text-sm focus:outline-none ${
          hasError ? 'border-red-400 focus:border-red-500' : 'border-gray-300 focus:border-blue-500'
        }`}
      />
      {open && data && data.content.length > 0 && (
        <div className="absolute left-0 top-full z-20 mt-1 max-h-48 w-64 overflow-y-auto rounded-lg border border-gray-200 bg-white shadow-lg">
          {data.content.map(item => (
            <button
              key={item.id}
              type="button"
              onClick={() => {
                setQuery(item.name)
                onSelect(item)
                setOpen(false)
              }}
              className="flex w-full items-center px-3 py-2 text-left text-sm hover:bg-blue-50"
            >
              <span className="font-medium text-gray-900">{item.name}</span>
              <span className="ml-auto shrink-0 text-xs text-gray-400">{item.unitOfMeasure}</span>
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

// ── Page ──────────────────────────────────────────────────────────────────────

export default function PRCreatePage() {
  const navigate = useNavigate()
  const createPR = useCreatePR()
  const { data: sites } = useProjectSites()

  const {
    register,
    handleSubmit,
    control,
    setValue,
    watch,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      projectSiteId: '',
      neededBy: '',
      purpose: '',
      notes: '',
      lines: [{ itemId: '', itemName: '', unitOfMeasure: '', quantity: '', estimatedUnitPrice: '', notes: '' }],
    },
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'lines' })

  const linesValues = watch('lines')

  const onSubmit = async (values: FormValues) => {
    try {
      const pr = await createPR.mutateAsync({
        projectSiteId: values.projectSiteId || undefined,
        neededBy: values.neededBy,
        purpose: values.purpose,
        notes: values.notes || undefined,
        lines: values.lines.map(line => ({
          itemId: line.itemId,
          quantity: parseFloat(line.quantity),
          unitOfMeasure: line.unitOfMeasure,
          estimatedUnitPrice: line.estimatedUnitPrice
            ? parseFloat(line.estimatedUnitPrice)
            : undefined,
          notes: line.notes || undefined,
        })),
      })
      navigate(`/procurement/requisitions/${pr.id}`)
    } catch {
      // error handled by mutation onError toast
    }
  }

  return (
    <div>
      {/* Header */}
      <div className="mb-6 flex items-center gap-3">
        <Link to="/procurement/requisitions" className="text-sm text-blue-600 hover:underline">
          ← Requisitions
        </Link>
        <h1 className="text-2xl font-bold text-gray-900">New Purchase Requisition</h1>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
        {/* Header fields */}
        <div className="rounded-xl border border-gray-200 bg-white p-6">
          <h2 className="mb-4 text-sm font-semibold text-gray-700">Details</h2>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">
                Purpose <span className="text-red-500">*</span>
              </label>
              <input
                {...register('purpose')}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                placeholder="Brief description of the request"
              />
              {errors.purpose && (
                <p className="mt-1 text-xs text-red-500">{errors.purpose.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">
                Needed By <span className="text-red-500">*</span>
              </label>
              <input
                {...register('neededBy')}
                type="date"
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              />
              {errors.neededBy && (
                <p className="mt-1 text-xs text-red-500">{errors.neededBy.message}</p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">Project Site</label>
              <select
                {...register('projectSiteId')}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              >
                <option value="">— None —</option>
                {sites?.map(site => (
                  <option key={site.id} value={site.id}>
                    {site.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-gray-700">Notes</label>
              <input
                {...register('notes')}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                placeholder="Optional notes"
              />
            </div>
          </div>
        </div>

        {/* Line items */}
        <div className="rounded-xl border border-gray-200 bg-white p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-semibold text-gray-700">Line Items</h2>
            <button
              type="button"
              onClick={() =>
                append({
                  itemId: '',
                  itemName: '',
                  unitOfMeasure: '',
                  quantity: '',
                  estimatedUnitPrice: '',
                  notes: '',
                })
              }
              className="rounded-lg border border-blue-300 px-3 py-1.5 text-xs font-medium text-blue-600 hover:bg-blue-50"
            >
              + Add Line
            </button>
          </div>

          {errors.lines?.root && (
            <p className="mb-3 text-xs text-red-500">{errors.lines.root.message}</p>
          )}

          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-gray-100 text-left">
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">#</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Item</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">UOM</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Qty *</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Est. Unit Price</th>
                  <th className="pb-2 pr-3 text-xs font-medium text-gray-500">Notes</th>
                  <th className="pb-2 text-xs font-medium text-gray-500"></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-50">
                {fields.map((field, index) => (
                  <tr key={field.id}>
                    <td className="py-2 pr-3 text-xs text-gray-400">{index + 1}</td>
                    <td className="py-2 pr-3" style={{ minWidth: 200 }}>
                      <ItemPicker
                        initialName={linesValues[index]?.itemName ?? ''}
                        hasError={!!errors.lines?.[index]?.itemId}
                        onSelect={item => {
                          setValue(`lines.${index}.itemId`, item.id, { shouldValidate: true })
                          setValue(`lines.${index}.itemName`, item.name, { shouldValidate: true })
                          setValue(`lines.${index}.unitOfMeasure`, item.unitOfMeasure, {
                            shouldValidate: true,
                          })
                        }}
                      />
                      {errors.lines?.[index]?.itemId && (
                        <p className="mt-0.5 text-xs text-red-500">
                          {errors.lines[index].itemId?.message}
                        </p>
                      )}
                    </td>
                    <td className="py-2 pr-3" style={{ minWidth: 80 }}>
                      <input
                        {...register(`lines.${index}.unitOfMeasure`)}
                        readOnly
                        className="w-full rounded border border-gray-200 bg-gray-50 px-2 py-1.5 text-sm text-gray-500"
                      />
                    </td>
                    <td className="py-2 pr-3" style={{ minWidth: 90 }}>
                      <input
                        {...register(`lines.${index}.quantity`)}
                        type="number"
                        step="0.01"
                        min="0.01"
                        className="w-full rounded border border-gray-300 px-2 py-1.5 text-sm focus:border-blue-500 focus:outline-none"
                      />
                      {errors.lines?.[index]?.quantity && (
                        <p className="mt-0.5 text-xs text-red-500">
                          {errors.lines[index].quantity?.message}
                        </p>
                      )}
                    </td>
                    <td className="py-2 pr-3" style={{ minWidth: 110 }}>
                      <input
                        {...register(`lines.${index}.estimatedUnitPrice`)}
                        type="number"
                        step="0.01"
                        min="0"
                        className="w-full rounded border border-gray-300 px-2 py-1.5 text-sm focus:border-blue-500 focus:outline-none"
                      />
                    </td>
                    <td className="py-2 pr-3" style={{ minWidth: 140 }}>
                      <input
                        {...register(`lines.${index}.notes`)}
                        className="w-full rounded border border-gray-300 px-2 py-1.5 text-sm focus:border-blue-500 focus:outline-none"
                        placeholder="Optional"
                      />
                    </td>
                    <td className="py-2">
                      {fields.length > 1 && (
                        <button
                          type="button"
                          onClick={() => remove(index)}
                          className="text-red-400 hover:text-red-600"
                          title="Remove line"
                        >
                          ✕
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Submit */}
        <div className="flex justify-end gap-3">
          <Link
            to="/procurement/requisitions"
            className="rounded-lg px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
          >
            Cancel
          </Link>
          <button
            type="submit"
            disabled={createPR.isPending}
            className="rounded-lg bg-blue-600 px-5 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
          >
            {createPR.isPending ? 'Creating...' : 'Create Requisition'}
          </button>
        </div>
      </form>
    </div>
  )
}
