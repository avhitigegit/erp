import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  useLeaveRequests,
  useLeaveTypes,
  useLeaveBalance,
  useSubmitLeaveRequest,
  useCancelLeaveRequest,
  useApproveLeaveRequest,
  useRejectLeaveRequest,
} from '../../hooks/hr'
import { useEmployees } from '../../hooks/hr'

const leaveSchema = z.object({
  employeeId: z.string().min(1, 'Select employee'),
  leaveTypeId: z.string().min(1, 'Select leave type'),
  fromDate: z.string().min(1, 'Required'),
  toDate: z.string().min(1, 'Required'),
  reason: z.string(),
})
type LeaveForm = z.infer<typeof leaveSchema>

const STATUSES = ['', 'pending_approval', 'approved', 'rejected', 'cancelled']

function statusBadge(status: string) {
  const map: Record<string, string> = {
    pending_approval: 'bg-yellow-100 text-yellow-700',
    approved: 'bg-green-100 text-green-700',
    rejected: 'bg-red-100 text-red-700',
    cancelled: 'bg-gray-100 text-gray-500',
  }
  return (
    <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${map[status] ?? 'bg-gray-100 text-gray-600'}`}>
      {status.replace('_', ' ')}
    </span>
  )
}

export default function LeavePage() {
  const [tab, setTab] = useState<'requests' | 'balances'>('requests')
  const [statusFilter, setStatusFilter] = useState('')
  const [reqPage, setReqPage] = useState(0)
  const [showApply, setShowApply] = useState(false)
  const [balanceEmpId, setBalanceEmpId] = useState('')
  const [balanceYear, setBalanceYear] = useState(new Date().getFullYear())
  const [rejectId, setRejectId] = useState<string | null>(null)
  const [rejectComment, setRejectComment] = useState('')

  const { data: leaveRequestsPage, isLoading } = useLeaveRequests({
    status: statusFilter || undefined,
    page: reqPage,
    size: 20,
  })
  const { data: leaveTypes = [] } = useLeaveTypes()
  const { data: employeesPage } = useEmployees({ status: 'active', size: 100, page: 0 })
  const employees = employeesPage?.content ?? []

  const { data: leaveBalance } = useLeaveBalance(balanceEmpId, balanceYear)

  const submitLeave = useSubmitLeaveRequest()
  const cancelLeave = useCancelLeaveRequest()
  const approveLeave = useApproveLeaveRequest()
  const rejectLeave = useRejectLeaveRequest()

  const leaveRequests = leaveRequestsPage?.content ?? []
  const totalPages = leaveRequestsPage?.totalPages ?? 1

  const { register, handleSubmit, reset, formState: { errors } } = useForm<LeaveForm>({
    resolver: zodResolver(leaveSchema),
    defaultValues: { reason: '' },
  })

  function onApply(values: LeaveForm) {
    submitLeave.mutate(
      {
        employeeId: values.employeeId,
        leaveTypeId: values.leaveTypeId,
        fromDate: values.fromDate,
        toDate: values.toDate,
        reason: values.reason || undefined,
      },
      { onSuccess: () => { setShowApply(false); reset() } },
    )
  }

  function handleApprove(instanceId: string) {
    approveLeave.mutate({ instanceId })
  }

  function handleReject() {
    if (!rejectId) return
    rejectLeave.mutate({ instanceId: rejectId, comment: rejectComment }, {
      onSuccess: () => { setRejectId(null); setRejectComment('') },
    })
  }

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Leave Management</h1>
        <button
          onClick={() => { setShowApply(true); reset() }}
          className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700"
        >
          Apply Leave
        </button>
      </div>

      {/* Tabs */}
      <div className="flex border-b border-gray-200 mb-6">
        {(['requests', 'balances'] as const).map(t => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-5 py-2.5 text-sm font-medium border-b-2 transition-colors ${
              tab === t
                ? 'border-indigo-600 text-indigo-600'
                : 'border-transparent text-gray-500 hover:text-gray-700'
            }`}
          >
            {t === 'requests' ? 'Leave Requests' : 'Leave Balances'}
          </button>
        ))}
      </div>

      {/* Leave Requests tab */}
      {tab === 'requests' && (
        <>
          <div className="flex gap-3 mb-4">
            <select
              value={statusFilter}
              onChange={e => { setStatusFilter(e.target.value); setReqPage(0) }}
              className="border rounded-lg px-3 py-2 text-sm"
            >
              {STATUSES.map(s => (
                <option key={s} value={s}>{s === '' ? 'All Statuses' : s.replace('_', ' ')}</option>
              ))}
            </select>
          </div>

          <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
                  <tr>
                    <th className="py-2 px-3 text-left">Ref#</th>
                    <th className="py-2 px-3 text-left">Employee</th>
                    <th className="py-2 px-3 text-left">Leave Type</th>
                    <th className="py-2 px-3 text-left">From</th>
                    <th className="py-2 px-3 text-left">To</th>
                    <th className="py-2 px-3 text-center">Days</th>
                    <th className="py-2 px-3 text-left">Status</th>
                    <th className="py-2 px-3 text-left">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {isLoading ? (
                    <tr><td colSpan={8} className="py-8 text-center text-gray-500">Loading…</td></tr>
                  ) : leaveRequests.length === 0 ? (
                    <tr><td colSpan={8} className="py-8 text-center text-gray-500">No leave requests found</td></tr>
                  ) : leaveRequests.map(req => (
                    <tr key={req.id} className="border-t hover:bg-gray-50">
                      <td className="py-2 px-3 text-sm font-mono text-gray-500">{req.requestNumber}</td>
                      <td className="py-2 px-3 text-sm font-medium">{req.employeeName}</td>
                      <td className="py-2 px-3 text-sm">{req.leaveTypeName}</td>
                      <td className="py-2 px-3 text-sm">{req.fromDate}</td>
                      <td className="py-2 px-3 text-sm">{req.toDate}</td>
                      <td className="py-2 px-3 text-sm text-center font-medium">{req.daysRequested}</td>
                      <td className="py-2 px-3">{statusBadge(req.status)}</td>
                      <td className="py-2 px-3">
                        <div className="flex gap-2">
                          {req.status === 'pending_approval' && req.approvalInstanceId && (
                            <>
                              <button
                                onClick={() => handleApprove(req.approvalInstanceId!)}
                                className="text-xs text-green-600 hover:underline font-medium"
                              >
                                Approve
                              </button>
                              <button
                                onClick={() => setRejectId(req.approvalInstanceId)}
                                className="text-xs text-red-600 hover:underline font-medium"
                              >
                                Reject
                              </button>
                            </>
                          )}
                          {req.status === 'pending_approval' && (
                            <button
                              onClick={() => cancelLeave.mutate(req.id)}
                              className="text-xs text-gray-500 hover:underline"
                            >
                              Cancel
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {totalPages > 1 && (
              <div className="flex items-center justify-between p-3 border-t bg-gray-50">
                <button disabled={reqPage === 0} onClick={() => setReqPage(p => p - 1)} className="text-sm px-3 py-1 border rounded disabled:opacity-40 hover:bg-white">
                  Previous
                </button>
                <span className="text-sm text-gray-600">Page {reqPage + 1} of {totalPages}</span>
                <button disabled={reqPage >= totalPages - 1} onClick={() => setReqPage(p => p + 1)} className="text-sm px-3 py-1 border rounded disabled:opacity-40 hover:bg-white">
                  Next
                </button>
              </div>
            )}
          </div>
        </>
      )}

      {/* Leave Balances tab */}
      {tab === 'balances' && (
        <>
          <div className="flex gap-3 mb-4">
            <select
              value={balanceEmpId}
              onChange={e => setBalanceEmpId(e.target.value)}
              className="border rounded-lg px-3 py-2 text-sm w-72"
            >
              <option value="">— Select Employee —</option>
              {employees.map(emp => (
                <option key={emp.id} value={emp.id}>{emp.fullName} ({emp.empNumber})</option>
              ))}
            </select>
            <select
              value={balanceYear}
              onChange={e => setBalanceYear(Number(e.target.value))}
              className="border rounded-lg px-3 py-2 text-sm"
            >
              {[new Date().getFullYear() - 1, new Date().getFullYear()].map(y => (
                <option key={y} value={y}>{y}</option>
              ))}
            </select>
          </div>

          {!balanceEmpId ? (
            <div className="bg-white rounded-xl border border-dashed border-gray-300 p-12 text-center text-gray-400">
              <p className="text-sm">Select an employee to view their leave balances.</p>
            </div>
          ) : !leaveBalance ? (
            <div className="text-center text-gray-500 py-8">Loading…</div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              {leaveBalance.map(b => {
                const usedPct = b.entitled > 0 ? Math.min(100, (b.used / b.entitled) * 100) : 0
                return (
                  <div key={b.leaveTypeId} className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
                    <div className="flex items-center justify-between mb-2">
                      <span className="font-semibold text-gray-800">{b.leaveTypeName}</span>
                      <span className="text-xs text-gray-400">{b.leaveTypeCode}</span>
                    </div>
                    <div className="flex items-end justify-between mb-3">
                      <div>
                        <div className="text-2xl font-bold text-gray-900">{b.remaining}</div>
                        <div className="text-xs text-gray-500">days remaining</div>
                      </div>
                      <div className="text-right text-xs text-gray-500">
                        <div>{b.used} used</div>
                        <div>{b.entitled} entitled</div>
                      </div>
                    </div>
                    <div className="w-full bg-gray-100 rounded-full h-2">
                      <div
                        className={`h-2 rounded-full ${usedPct >= 80 ? 'bg-red-400' : 'bg-indigo-500'}`}
                        style={{ width: `${usedPct}%` }}
                      />
                    </div>
                  </div>
                )
              })}
              {leaveBalance.length === 0 && (
                <div className="col-span-3 text-center text-gray-400 py-8">
                  No leave entitlements found for {balanceYear}. Grant entitlements first.
                </div>
              )}
            </div>
          )}
        </>
      )}

      {/* Apply Leave modal */}
      {showApply && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-md shadow-xl">
            <h2 className="text-lg font-bold mb-4">Apply for Leave</h2>
            <form onSubmit={handleSubmit(onApply)} className="space-y-4">
              <div>
                <label className="block text-sm font-medium mb-1">Employee *</label>
                <select {...register('employeeId')} className="w-full border rounded-lg px-3 py-2 text-sm">
                  <option value="">— select —</option>
                  {employees.map(emp => (
                    <option key={emp.id} value={emp.id}>{emp.fullName} ({emp.empNumber})</option>
                  ))}
                </select>
                {errors.employeeId && <p className="text-xs text-red-500 mt-1">{errors.employeeId.message}</p>}
              </div>
              <div>
                <label className="block text-sm font-medium mb-1">Leave Type *</label>
                <select {...register('leaveTypeId')} className="w-full border rounded-lg px-3 py-2 text-sm">
                  <option value="">— select —</option>
                  {leaveTypes.map(lt => (
                    <option key={lt.id} value={lt.id}>{lt.name} ({lt.daysPerYear}d/yr)</option>
                  ))}
                </select>
                {errors.leaveTypeId && <p className="text-xs text-red-500 mt-1">{errors.leaveTypeId.message}</p>}
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium mb-1">From Date *</label>
                  <input {...register('fromDate')} type="date" className="w-full border rounded-lg px-3 py-2 text-sm" />
                  {errors.fromDate && <p className="text-xs text-red-500 mt-1">{errors.fromDate.message}</p>}
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1">To Date *</label>
                  <input {...register('toDate')} type="date" className="w-full border rounded-lg px-3 py-2 text-sm" />
                  {errors.toDate && <p className="text-xs text-red-500 mt-1">{errors.toDate.message}</p>}
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium mb-1">Reason</label>
                <textarea {...register('reason')} rows={2} className="w-full border rounded-lg px-3 py-2 text-sm" />
              </div>
              <div className="flex gap-3 pt-2">
                <button
                  type="submit"
                  disabled={submitLeave.isPending}
                  className="flex-1 bg-indigo-600 text-white rounded-lg py-2 font-medium hover:bg-indigo-700 disabled:opacity-50"
                >
                  {submitLeave.isPending ? 'Submitting…' : 'Submit Request'}
                </button>
                <button
                  type="button"
                  onClick={() => { setShowApply(false); reset() }}
                  className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Reject comment modal */}
      {rejectId && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-sm shadow-xl">
            <h2 className="text-lg font-bold mb-3">Reject Leave Request</h2>
            <textarea
              value={rejectComment}
              onChange={e => setRejectComment(e.target.value)}
              placeholder="Reason for rejection (optional)"
              rows={3}
              className="w-full border rounded-lg px-3 py-2 text-sm mb-4"
            />
            <div className="flex gap-3">
              <button
                onClick={handleReject}
                disabled={rejectLeave.isPending}
                className="flex-1 bg-red-600 text-white rounded-lg py-2 font-medium hover:bg-red-700 disabled:opacity-50"
              >
                {rejectLeave.isPending ? 'Rejecting…' : 'Reject'}
              </button>
              <button
                onClick={() => { setRejectId(null); setRejectComment('') }}
                className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
