import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  useSuppliers,
  useCreateSupplier,
  useUpdateSupplier,
  useDeactivateSupplier,
} from '../../hooks/procurement'
import { useDebounce } from '../../hooks/useDebounce'
import type { SupplierListItem } from '../../types/procurement'

const schema = z.object({
  code: z.string().min(1, 'Required'),
  name: z.string().min(1, 'Required'),
  contactPerson: z.string(),
  phone: z.string(),
  email: z.string(),
  address: z.string(),
  paymentTerms: z.enum(['cash', 'credit']),
  creditLimit: z.string(),
  creditDays: z.string(),
  ratingNotes: z.string(),
})

type FormValues = z.infer<typeof schema>

function StatusBadge({ status }: { status: string }) {
  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ${
        status === 'ACTIVE' ? 'bg-green-100 text-green-700' : 'bg-gray-100 text-gray-700'
      }`}
    >
      {status}
    </span>
  )
}

const EMPTY_FORM: FormValues = {
  code: '',
  name: '',
  contactPerson: '',
  phone: '',
  email: '',
  address: '',
  paymentTerms: 'cash',
  creditLimit: '',
  creditDays: '',
  ratingNotes: '',
}

export default function SupplierListPage() {
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)
  const [modalOpen, setModalOpen] = useState(false)
  const [editingId, setEditingId] = useState<string | null>(null)

  const debouncedSearch = useDebounce(search, 300)

  const { data, isLoading } = useSuppliers({
    search: debouncedSearch || undefined,
    status: statusFilter || undefined,
    page,
    size: 20,
  })
  const createMutation = useCreateSupplier()
  const updateMutation = useUpdateSupplier()
  const deactivateMutation = useDeactivateSupplier()

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: EMPTY_FORM,
  })

  const openCreate = () => {
    setEditingId(null)
    reset(EMPTY_FORM)
    setModalOpen(true)
  }

  const openEdit = (s: SupplierListItem) => {
    setEditingId(s.id)
    reset({
      code: s.code,
      name: s.name,
      contactPerson: s.contactPerson ?? '',
      phone: s.phone ?? '',
      email: s.email ?? '',
      address: '',
      paymentTerms: s.paymentTerms === 'credit' ? 'credit' : 'cash',
      creditLimit: '',
      creditDays: '',
      ratingNotes: '',
    })
    setModalOpen(true)
  }

  const onSubmit = async (values: FormValues) => {
    try {
      const creditLimit = values.creditLimit ? parseFloat(values.creditLimit) : undefined
      const creditDays = values.creditDays ? parseInt(values.creditDays) : undefined

      if (editingId) {
        await updateMutation.mutateAsync({
          id: editingId,
          data: {
            name: values.name,
            contactPerson: values.contactPerson || undefined,
            phone: values.phone || undefined,
            email: values.email || undefined,
            address: values.address || undefined,
            paymentTerms: values.paymentTerms,
            creditLimit,
            creditDays,
            ratingNotes: values.ratingNotes || undefined,
          },
        })
      } else {
        await createMutation.mutateAsync({
          code: values.code,
          name: values.name,
          contactPerson: values.contactPerson || undefined,
          phone: values.phone || undefined,
          email: values.email || undefined,
          address: values.address || undefined,
          paymentTerms: values.paymentTerms,
          creditLimit,
          creditDays,
          ratingNotes: values.ratingNotes || undefined,
        })
      }
      setModalOpen(false)
    } catch {
      // error handled by mutation onError toast
    }
  }

  const totalPages = data?.totalPages ?? 0
  const isMutating = createMutation.isPending || updateMutation.isPending

  return (
    <div>
      {/* Header */}
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Suppliers</h1>
        <button
          onClick={openCreate}
          className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
        >
          Add Supplier
        </button>
      </div>

      {/* Filters */}
      <div className="mb-4 flex gap-3">
        <input
          type="text"
          placeholder="Search suppliers..."
          value={search}
          onChange={e => {
            setSearch(e.target.value)
            setPage(0)
          }}
          className="w-64 rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
        />
        <select
          value={statusFilter}
          onChange={e => {
            setStatusFilter(e.target.value)
            setPage(0)
          }}
          className="rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
        >
          <option value="">All Status</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>
      </div>

      {/* Table */}
      <div className="rounded-xl border border-gray-200 bg-white">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-gray-100 bg-gray-50 text-left">
              <th className="px-4 py-3 font-medium text-gray-600">Code</th>
              <th className="px-4 py-3 font-medium text-gray-600">Name</th>
              <th className="px-4 py-3 font-medium text-gray-600">Contact</th>
              <th className="px-4 py-3 font-medium text-gray-600">Phone</th>
              <th className="px-4 py-3 font-medium text-gray-600">Payment</th>
              <th className="px-4 py-3 text-right font-medium text-gray-600">Balance</th>
              <th className="px-4 py-3 font-medium text-gray-600">Status</th>
              <th className="px-4 py-3 font-medium text-gray-600">Actions</th>
            </tr>
          </thead>
          <tbody>
            {isLoading && (
              <tr>
                <td colSpan={8} className="py-12 text-center text-gray-400">
                  Loading...
                </td>
              </tr>
            )}
            {!isLoading && data?.content.length === 0 && (
              <tr>
                <td colSpan={8} className="py-12 text-center text-gray-400">
                  No suppliers found
                </td>
              </tr>
            )}
            {data?.content.map(s => (
              <tr key={s.id} className="border-b border-gray-50 hover:bg-gray-50">
                <td className="px-4 py-3 font-mono text-xs text-gray-500">{s.code}</td>
                <td className="px-4 py-3 font-medium text-gray-900">{s.name}</td>
                <td className="px-4 py-3 text-gray-600">{s.contactPerson ?? '—'}</td>
                <td className="px-4 py-3 text-gray-600">{s.phone ?? '—'}</td>
                <td className="px-4 py-3 capitalize text-gray-600">{s.paymentTerms}</td>
                <td className="px-4 py-3 text-right tabular-nums text-gray-900">
                  {s.outstandingBalance.toLocaleString(undefined, { minimumFractionDigits: 2 })}
                </td>
                <td className="px-4 py-3">
                  <StatusBadge status={s.status} />
                </td>
                <td className="px-4 py-3">
                  <div className="flex gap-3">
                    <button
                      onClick={() => openEdit(s)}
                      className="text-xs font-medium text-blue-600 hover:text-blue-800"
                    >
                      Edit
                    </button>
                    {s.status === 'ACTIVE' && (
                      <button
                        onClick={() => deactivateMutation.mutate(s.id)}
                        className="text-xs font-medium text-red-500 hover:text-red-700"
                      >
                        Deactivate
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-gray-100 px-4 py-3">
            <span className="text-xs text-gray-500">
              Page {page + 1} of {totalPages} &middot; {data?.totalElements} suppliers
            </span>
            <div className="flex gap-2">
              <button
                disabled={page === 0}
                onClick={() => setPage(p => p - 1)}
                className="rounded px-3 py-1 text-xs font-medium disabled:text-gray-300 enabled:hover:bg-gray-100"
              >
                Prev
              </button>
              <button
                disabled={page >= totalPages - 1}
                onClick={() => setPage(p => p + 1)}
                className="rounded px-3 py-1 text-xs font-medium disabled:text-gray-300 enabled:hover:bg-gray-100"
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
            <h2 className="mb-5 text-lg font-semibold text-gray-900">
              {editingId ? 'Edit Supplier' : 'Add Supplier'}
            </h2>

            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">Code *</label>
                  <input
                    {...register('code')}
                    disabled={!!editingId}
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm disabled:bg-gray-50 focus:border-blue-500 focus:outline-none"
                  />
                  {errors.code && (
                    <p className="mt-1 text-xs text-red-500">{errors.code.message}</p>
                  )}
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">Name *</label>
                  <input
                    {...register('name')}
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  />
                  {errors.name && (
                    <p className="mt-1 text-xs text-red-500">{errors.name.message}</p>
                  )}
                </div>
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">
                    Contact Person
                  </label>
                  <input
                    {...register('contactPerson')}
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">Phone</label>
                  <input
                    {...register('phone')}
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-gray-700">Email</label>
                <input
                  {...register('email')}
                  type="email"
                  className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-gray-700">Address</label>
                <textarea
                  {...register('address')}
                  rows={2}
                  className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-3 gap-4">
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">
                    Payment Terms
                  </label>
                  <select
                    {...register('paymentTerms')}
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  >
                    <option value="cash">Cash</option>
                    <option value="credit">Credit</option>
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">
                    Credit Limit
                  </label>
                  <input
                    {...register('creditLimit')}
                    type="number"
                    step="0.01"
                    min="0"
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-gray-700">
                    Credit Days
                  </label>
                  <input
                    {...register('creditDays')}
                    type="number"
                    min="0"
                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-gray-700">
                  Rating Notes
                </label>
                <textarea
                  {...register('ratingNotes')}
                  rows={2}
                  className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                />
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-lg px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={isMutating}
                  className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
                >
                  {isMutating ? 'Saving...' : 'Save'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
