import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useEmployees, useCreateEmployee, useTerminateEmployee } from '../../hooks/hr'
import { useProjectSites } from '../../hooks/procurement'
import type { Employee } from '../../types/hr'

const empSchema = z.object({
  // Step 1 — Personal
  firstName: z.string().min(1, 'Required'),
  lastName: z.string().min(1, 'Required'),
  nicNumber: z.string(),
  phone: z.string(),
  email: z.string(),
  emergencyContactName: z.string(),
  emergencyContactPhone: z.string(),
  // Step 2 — Employment
  type: z.enum(['permanent', 'contract', 'casual_daily']),
  designation: z.string(),
  department: z.string(),
  projectSiteId: z.string(),
  joinDate: z.string().min(1, 'Required'),
  endDate: z.string(),
  // Step 3 — Payroll
  basicSalary: z.string(),
  dailyRate: z.string(),
  epfNumber: z.string(),
  // Step 4 — Bank
  bankName: z.string(),
  branch: z.string(),
  accountNumber: z.string(),
})
type EmpForm = z.infer<typeof empSchema>

const STEP_LABELS = ['Personal', 'Employment', 'Payroll', 'Bank']

function typeBadge(type: string) {
  const map: Record<string, string> = {
    permanent: 'bg-blue-100 text-blue-700',
    contract: 'bg-purple-100 text-purple-700',
    casual_daily: 'bg-orange-100 text-orange-700',
  }
  const label: Record<string, string> = {
    permanent: 'Permanent',
    contract: 'Contract',
    casual_daily: 'Casual',
  }
  return (
    <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${map[type] ?? 'bg-gray-100 text-gray-600'}`}>
      {label[type] ?? type}
    </span>
  )
}

function statusBadge(status: string) {
  const map: Record<string, string> = {
    active: 'bg-green-100 text-green-700',
    inactive: 'bg-gray-100 text-gray-500',
    terminated: 'bg-red-100 text-red-700',
  }
  return (
    <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${map[status] ?? 'bg-gray-100 text-gray-600'}`}>
      {status}
    </span>
  )
}

export default function EmployeesPage() {
  const [search, setSearch] = useState('')
  const [typeFilter, setTypeFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('active')
  const [siteFilter, setSiteFilter] = useState('')
  const [page, setPage] = useState(0)
  const [showModal, setShowModal] = useState(false)
  const [step, setStep] = useState(1)
  const [terminateId, setTerminateId] = useState<string | null>(null)

  const { data: employeesPage, isLoading } = useEmployees({
    search: search || undefined,
    type: typeFilter || undefined,
    status: statusFilter || undefined,
    projectSiteId: siteFilter || undefined,
    page,
    size: 20,
  })
  const { data: sites = [] } = useProjectSites()
  const createEmployee = useCreateEmployee()
  const terminateEmployee = useTerminateEmployee()

  const employees = employeesPage?.content ?? []
  const totalPages = employeesPage?.totalPages ?? 1

  const { register, handleSubmit, watch, reset, formState: { errors } } = useForm<EmpForm>({
    resolver: zodResolver(empSchema),
    defaultValues: {
      type: 'permanent',
      joinDate: new Date().toISOString().slice(0, 10),
    },
  })
  const empType = watch('type')

  function openAdd() {
    reset()
    setStep(1)
    setShowModal(true)
  }

  function onSubmit(values: EmpForm) {
    createEmployee.mutate({
      firstName: values.firstName,
      lastName: values.lastName,
      nicNumber: values.nicNumber || undefined,
      type: values.type,
      designation: values.designation || undefined,
      department: values.department || undefined,
      projectSiteId: values.projectSiteId || undefined,
      joinDate: values.joinDate,
      endDate: values.endDate || undefined,
      bankName: values.bankName || undefined,
      branch: values.branch || undefined,
      accountNumber: values.accountNumber || undefined,
      basicSalary: values.basicSalary ? Number(values.basicSalary) : undefined,
      dailyRate: values.dailyRate ? Number(values.dailyRate) : undefined,
      epfNumber: values.epfNumber || undefined,
      phone: values.phone || undefined,
      email: values.email || undefined,
      emergencyContactName: values.emergencyContactName || undefined,
      emergencyContactPhone: values.emergencyContactPhone || undefined,
    }, { onSuccess: () => { setShowModal(false); reset() } })
  }

  function confirmTerminate(id: string) {
    terminateEmployee.mutate(id, { onSuccess: () => setTerminateId(null) })
  }

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Employees</h1>
        <button
          onClick={openAdd}
          className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700"
        >
          + Add Employee
        </button>
      </div>

      {/* Filters */}
      <div className="flex flex-wrap gap-3 mb-4">
        <input
          type="text"
          placeholder="Search name or number…"
          value={search}
          onChange={e => { setSearch(e.target.value); setPage(0) }}
          className="border rounded-lg px-3 py-2 text-sm w-56"
        />
        <select
          value={typeFilter}
          onChange={e => { setTypeFilter(e.target.value); setPage(0) }}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          <option value="">All Types</option>
          <option value="permanent">Permanent</option>
          <option value="contract">Contract</option>
          <option value="casual_daily">Casual Daily</option>
        </select>
        <select
          value={siteFilter}
          onChange={e => { setSiteFilter(e.target.value); setPage(0) }}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          <option value="">All Sites</option>
          {sites.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
        </select>
        <select
          value={statusFilter}
          onChange={e => { setStatusFilter(e.target.value); setPage(0) }}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          <option value="">All Statuses</option>
          <option value="active">Active</option>
          <option value="inactive">Inactive</option>
          <option value="terminated">Terminated</option>
        </select>
      </div>

      {/* Table */}
      <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
              <tr>
                <th className="py-2 px-3 text-left">Emp #</th>
                <th className="py-2 px-3 text-left">Name</th>
                <th className="py-2 px-3 text-left">Type</th>
                <th className="py-2 px-3 text-left">Designation</th>
                <th className="py-2 px-3 text-left">Department</th>
                <th className="py-2 px-3 text-right">Basic / Daily</th>
                <th className="py-2 px-3 text-left">Status</th>
                <th className="py-2 px-3 text-left">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td colSpan={8} className="py-8 text-center text-gray-500">Loading…</td></tr>
              ) : employees.length === 0 ? (
                <tr><td colSpan={8} className="py-8 text-center text-gray-500">No employees found</td></tr>
              ) : employees.map((emp: Employee) => (
                <tr key={emp.id} className="border-t hover:bg-gray-50">
                  <td className="py-2 px-3 text-sm font-mono text-gray-600">{emp.empNumber}</td>
                  <td className="py-2 px-3 text-sm font-medium">{emp.fullName}</td>
                  <td className="py-2 px-3">{typeBadge(emp.type)}</td>
                  <td className="py-2 px-3 text-sm text-gray-600">{emp.designation ?? '—'}</td>
                  <td className="py-2 px-3 text-sm text-gray-600">{emp.department ?? '—'}</td>
                  <td className="py-2 px-3 text-sm text-right">
                    {emp.type === 'casual_daily'
                      ? emp.dailyRate != null ? `LKR ${emp.dailyRate.toLocaleString()}/day` : '—'
                      : emp.basicSalary != null ? `LKR ${emp.basicSalary.toLocaleString()}` : '—'}
                  </td>
                  <td className="py-2 px-3">{statusBadge(emp.status)}</td>
                  <td className="py-2 px-3">
                    {emp.status === 'active' && (
                      <button
                        onClick={() => setTerminateId(emp.id)}
                        className="text-xs text-red-600 hover:underline"
                      >
                        Terminate
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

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

      {/* Terminate confirmation */}
      {terminateId && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-sm shadow-xl">
            <h2 className="text-lg font-bold mb-2">Terminate Employee?</h2>
            <p className="text-sm text-gray-600 mb-6">This will mark the employee as terminated. This action cannot be undone.</p>
            <div className="flex gap-3">
              <button
                onClick={() => confirmTerminate(terminateId)}
                disabled={terminateEmployee.isPending}
                className="flex-1 bg-red-600 text-white rounded-lg py-2 font-medium hover:bg-red-700 disabled:opacity-50"
              >
                {terminateEmployee.isPending ? 'Terminating…' : 'Terminate'}
              </button>
              <button
                onClick={() => setTerminateId(null)}
                className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Add Employee multi-step modal */}
      {showModal && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-xl shadow-xl max-h-[90vh] overflow-y-auto">
            {/* Stepper */}
            <div className="flex items-center justify-between mb-6">
              {STEP_LABELS.map((label, i) => (
                <div key={label} className="flex items-center">
                  <div className={`flex items-center justify-center w-7 h-7 rounded-full text-xs font-bold ${
                    step > i + 1 ? 'bg-indigo-600 text-white'
                    : step === i + 1 ? 'bg-indigo-600 text-white'
                    : 'bg-gray-200 text-gray-500'
                  }`}>
                    {step > i + 1 ? '✓' : i + 1}
                  </div>
                  <span className={`ml-1.5 text-xs font-medium ${step === i + 1 ? 'text-indigo-600' : 'text-gray-400'}`}>
                    {label}
                  </span>
                  {i < STEP_LABELS.length - 1 && (
                    <div className={`mx-3 h-px w-8 ${step > i + 1 ? 'bg-indigo-600' : 'bg-gray-200'}`} />
                  )}
                </div>
              ))}
            </div>

            <form onSubmit={handleSubmit(onSubmit)}>
              {/* Step 1 — Personal */}
              {step === 1 && (
                <div className="space-y-4">
                  <h3 className="font-semibold text-gray-800">Personal Information</h3>
                  <div className="grid grid-cols-2 gap-4">
                    <div>
                      <label className="block text-sm font-medium mb-1">First Name *</label>
                      <input {...register('firstName')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                      {errors.firstName && <p className="text-xs text-red-500 mt-1">{errors.firstName.message}</p>}
                    </div>
                    <div>
                      <label className="block text-sm font-medium mb-1">Last Name *</label>
                      <input {...register('lastName')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                      {errors.lastName && <p className="text-xs text-red-500 mt-1">{errors.lastName.message}</p>}
                    </div>
                  </div>
                  <div>
                    <label className="block text-sm font-medium mb-1">NIC Number</label>
                    <input {...register('nicNumber')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="e.g. 991234567V" />
                  </div>
                  <div className="grid grid-cols-2 gap-4">
                    <div>
                      <label className="block text-sm font-medium mb-1">Phone</label>
                      <input {...register('phone')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                    </div>
                    <div>
                      <label className="block text-sm font-medium mb-1">Email</label>
                      <input {...register('email')} type="email" className="w-full border rounded-lg px-3 py-2 text-sm" />
                    </div>
                  </div>
                  <div className="grid grid-cols-2 gap-4">
                    <div>
                      <label className="block text-sm font-medium mb-1">Emergency Contact</label>
                      <input {...register('emergencyContactName')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="Name" />
                    </div>
                    <div>
                      <label className="block text-sm font-medium mb-1">Emergency Phone</label>
                      <input {...register('emergencyContactPhone')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                    </div>
                  </div>
                </div>
              )}

              {/* Step 2 — Employment */}
              {step === 2 && (
                <div className="space-y-4">
                  <h3 className="font-semibold text-gray-800">Employment Details</h3>
                  <div>
                    <label className="block text-sm font-medium mb-1">Employee Type *</label>
                    <select {...register('type')} className="w-full border rounded-lg px-3 py-2 text-sm">
                      <option value="permanent">Permanent</option>
                      <option value="contract">Contract</option>
                      <option value="casual_daily">Casual Daily</option>
                    </select>
                  </div>
                  <div className="grid grid-cols-2 gap-4">
                    <div>
                      <label className="block text-sm font-medium mb-1">Designation</label>
                      <input {...register('designation')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="e.g. Engineer" />
                    </div>
                    <div>
                      <label className="block text-sm font-medium mb-1">Department</label>
                      <input {...register('department')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="e.g. Operations" />
                    </div>
                  </div>
                  <div>
                    <label className="block text-sm font-medium mb-1">Project / Site</label>
                    <select {...register('projectSiteId')} className="w-full border rounded-lg px-3 py-2 text-sm">
                      <option value="">— Head Office —</option>
                      {sites.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
                    </select>
                  </div>
                  <div className="grid grid-cols-2 gap-4">
                    <div>
                      <label className="block text-sm font-medium mb-1">Join Date *</label>
                      <input {...register('joinDate')} type="date" className="w-full border rounded-lg px-3 py-2 text-sm" />
                      {errors.joinDate && <p className="text-xs text-red-500 mt-1">{errors.joinDate.message}</p>}
                    </div>
                    <div>
                      <label className="block text-sm font-medium mb-1">End Date</label>
                      <input {...register('endDate')} type="date" className="w-full border rounded-lg px-3 py-2 text-sm" />
                    </div>
                  </div>
                </div>
              )}

              {/* Step 3 — Payroll */}
              {step === 3 && (
                <div className="space-y-4">
                  <h3 className="font-semibold text-gray-800">Payroll Configuration</h3>
                  {empType !== 'casual_daily' ? (
                    <div>
                      <label className="block text-sm font-medium mb-1">Basic Monthly Salary (LKR)</label>
                      <input
                        {...register('basicSalary')}
                        type="number"
                        step="0.01"
                        className="w-full border rounded-lg px-3 py-2 text-sm"
                        placeholder="0.00"
                      />
                    </div>
                  ) : (
                    <div>
                      <label className="block text-sm font-medium mb-1">Daily Rate (LKR)</label>
                      <input
                        {...register('dailyRate')}
                        type="number"
                        step="0.01"
                        className="w-full border rounded-lg px-3 py-2 text-sm"
                        placeholder="0.00"
                      />
                    </div>
                  )}
                  <div>
                    <label className="block text-sm font-medium mb-1">EPF Number</label>
                    <input {...register('epfNumber')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="e.g. 12345" />
                  </div>
                  <p className="text-xs text-gray-400">EPF (8% employee / 12% employer) and ETF (3%) will be computed automatically on payroll runs.</p>
                </div>
              )}

              {/* Step 4 — Bank */}
              {step === 4 && (
                <div className="space-y-4">
                  <h3 className="font-semibold text-gray-800">Bank Account</h3>
                  <div>
                    <label className="block text-sm font-medium mb-1">Bank Name</label>
                    <input {...register('bankName')} className="w-full border rounded-lg px-3 py-2 text-sm" placeholder="e.g. Commercial Bank" />
                  </div>
                  <div className="grid grid-cols-2 gap-4">
                    <div>
                      <label className="block text-sm font-medium mb-1">Branch</label>
                      <input {...register('branch')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                    </div>
                    <div>
                      <label className="block text-sm font-medium mb-1">Account Number</label>
                      <input {...register('accountNumber')} className="w-full border rounded-lg px-3 py-2 text-sm" />
                    </div>
                  </div>
                </div>
              )}

              {/* Navigation */}
              <div className="flex gap-3 pt-6">
                {step > 1 && (
                  <button
                    type="button"
                    onClick={() => setStep(s => s - 1)}
                    className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50"
                  >
                    Back
                  </button>
                )}
                {step < 4 ? (
                  <button
                    type="button"
                    onClick={() => setStep(s => s + 1)}
                    className="flex-1 bg-indigo-600 text-white rounded-lg py-2 font-medium hover:bg-indigo-700"
                  >
                    Next
                  </button>
                ) : (
                  <button
                    type="submit"
                    disabled={createEmployee.isPending}
                    className="flex-1 bg-indigo-600 text-white rounded-lg py-2 font-medium hover:bg-indigo-700 disabled:opacity-50"
                  >
                    {createEmployee.isPending ? 'Saving…' : 'Create Employee'}
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => { setShowModal(false); reset() }}
                  className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50"
                >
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
