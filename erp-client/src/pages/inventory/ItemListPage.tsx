import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useItems, useItemCategories, useCreateItem } from '../../hooks/inventory'
import { useDebounce } from '../../hooks/useDebounce'

const schema = z.object({
  code: z.string().min(1, 'Required'),
  name: z.string().min(1, 'Required'),
  categoryId: z.string(),
  unitOfMeasure: z.string().min(1, 'Required'),
  reorderLevel: z.string(),
})
type FormValues = z.infer<typeof schema>

function StatusBadge({ status }: { status: string }) {
  const cls =
    status === 'active'
      ? 'bg-green-100 text-green-800'
      : 'bg-red-100 text-red-700'
  return (
    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-semibold capitalize ${cls}`}>
      {status}
    </span>
  )
}

export default function ItemListPage() {
  const [search, setSearch] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [page, setPage] = useState(0)
  const [showModal, setShowModal] = useState(false)

  const debouncedSearch = useDebounce(search, 300)
  const { data: categories } = useItemCategories()
  const { data, isLoading } = useItems({
    search: debouncedSearch || undefined,
    categoryId: categoryId || undefined,
    page,
    size: 15,
  })
  const createItem = useCreateItem()

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      code: '',
      name: '',
      categoryId: '',
      unitOfMeasure: '',
      reorderLevel: '',
    },
  })

  function openModal() {
    reset({ code: '', name: '', categoryId: '', unitOfMeasure: '', reorderLevel: '' })
    setShowModal(true)
  }

  function onSubmit(values: FormValues) {
    createItem.mutate(
      {
        code: values.code,
        name: values.name,
        categoryId: values.categoryId || undefined,
        unitOfMeasure: values.unitOfMeasure,
        reorderLevel: values.reorderLevel ? Number(values.reorderLevel) : undefined,
      },
      { onSuccess: () => setShowModal(false) },
    )
  }

  const items = data?.content ?? []
  const totalPages = data?.totalPages ?? 0

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold text-gray-900">Items & Categories</h1>

      <div className="flex gap-4">
        {/* Category sidebar */}
        <aside className="w-44 shrink-0">
          <div className="rounded-xl border border-gray-200 bg-white p-3">
            <p className="mb-2 text-xs font-700 uppercase tracking-wide text-gray-500">Categories</p>
            <button
              onClick={() => { setCategoryId(''); setPage(0) }}
              className={`mb-0.5 w-full rounded-lg px-3 py-2 text-left text-sm font-medium transition-colors ${
                categoryId === ''
                  ? 'bg-amber-700 text-white'
                  : 'text-gray-700 hover:bg-gray-100'
              }`}
            >
              All Items
            </button>
            {categories?.map(cat => (
              <button
                key={cat.id}
                onClick={() => { setCategoryId(cat.id); setPage(0) }}
                className={`mb-0.5 w-full rounded-lg px-3 py-2 text-left text-sm transition-colors ${
                  categoryId === cat.id
                    ? 'bg-amber-700 text-white'
                    : 'text-gray-700 hover:bg-gray-100'
                }`}
              >
                {cat.name}
              </button>
            ))}
          </div>
        </aside>

        {/* Main content */}
        <div className="flex-1 min-w-0">
          {/* Toolbar */}
          <div className="mb-4 flex items-center gap-3">
            <input
              type="text"
              placeholder="Search items..."
              value={search}
              onChange={e => { setSearch(e.target.value); setPage(0) }}
              className="h-9 w-64 rounded-lg border border-gray-200 px-3 text-sm focus:border-amber-500 focus:outline-none"
            />
            <div className="flex-1" />
            <button
              onClick={openModal}
              className="rounded-lg bg-amber-700 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-800"
            >
              + Add Item
            </button>
          </div>

          {/* Table */}
          <div className="rounded-xl border border-gray-200 bg-white overflow-hidden">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-gray-100 bg-gray-50">
                  <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Code</th>
                  <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Name</th>
                  <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Category</th>
                  <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">UOM</th>
                  <th className="px-4 py-3 text-right text-xs font-600 uppercase tracking-wide text-gray-500">Reorder Lvl</th>
                  <th className="px-4 py-3 text-left text-xs font-600 uppercase tracking-wide text-gray-500">Status</th>
                </tr>
              </thead>
              <tbody>
                {isLoading ? (
                  <tr>
                    <td colSpan={6} className="py-12 text-center text-gray-400 text-sm">Loading…</td>
                  </tr>
                ) : items.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="py-12 text-center text-gray-400 text-sm">No items found</td>
                  </tr>
                ) : (
                  items.map(item => (
                    <tr key={item.id} className="border-b border-gray-50 hover:bg-gray-50">
                      <td className="px-4 py-3 font-mono text-xs text-gray-600">{item.code}</td>
                      <td className="px-4 py-3 font-medium text-gray-900">{item.name}</td>
                      <td className="px-4 py-3 text-gray-600">{item.categoryName ?? '—'}</td>
                      <td className="px-4 py-3 text-gray-600">{item.unitOfMeasure}</td>
                      <td className="px-4 py-3 text-right text-gray-600">
                        {item.reorderLevel != null ? item.reorderLevel : '—'}
                      </td>
                      <td className="px-4 py-3">
                        <StatusBadge status={item.status} />
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>

            {/* Pagination */}
            {totalPages > 1 && (
              <div className="flex items-center justify-between border-t border-gray-100 px-4 py-3">
                <span className="text-xs text-gray-500">
                  Page {page + 1} of {totalPages} — {data?.totalElements} items
                </span>
                <div className="flex gap-2">
                  <button
                    disabled={page === 0}
                    onClick={() => setPage(p => p - 1)}
                    className="rounded-lg border border-gray-200 px-3 py-1.5 text-xs font-medium disabled:opacity-40 hover:bg-gray-50"
                  >
                    Previous
                  </button>
                  <button
                    disabled={page + 1 >= totalPages}
                    onClick={() => setPage(p => p + 1)}
                    className="rounded-lg border border-gray-200 px-3 py-1.5 text-xs font-medium disabled:opacity-40 hover:bg-gray-50"
                  >
                    Next
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Add Item Modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h2 className="mb-5 text-lg font-bold text-gray-900">Add Item</h2>
            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-gray-700">Item Code *</label>
                  <input
                    {...register('code')}
                    className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                    placeholder="e.g. PUMP-001"
                  />
                  {errors.code && <p className="mt-1 text-xs text-red-500">{errors.code.message}</p>}
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-gray-700">Unit of Measure *</label>
                  <input
                    {...register('unitOfMeasure')}
                    className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                    placeholder="e.g. Unit, Kg, Ltr"
                  />
                  {errors.unitOfMeasure && (
                    <p className="mt-1 text-xs text-red-500">{errors.unitOfMeasure.message}</p>
                  )}
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-gray-700">Name *</label>
                <input
                  {...register('name')}
                  className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                  placeholder="Item description"
                />
                {errors.name && <p className="mt-1 text-xs text-red-500">{errors.name.message}</p>}
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-gray-700">Category</label>
                  <select
                    {...register('categoryId')}
                    className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                  >
                    <option value="">— None —</option>
                    {categories?.map(c => (
                      <option key={c.id} value={c.id}>{c.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-gray-700">Reorder Level</label>
                  <input
                    {...register('reorderLevel')}
                    type="number"
                    min="0"
                    className="w-full rounded-lg border border-gray-200 px-3 py-2 text-sm focus:border-amber-500 focus:outline-none"
                    placeholder="0"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="rounded-lg border border-gray-200 px-4 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={createItem.isPending}
                  className="rounded-lg bg-amber-700 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-800 disabled:opacity-50"
                >
                  {createItem.isPending ? 'Saving…' : 'Save Item'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
