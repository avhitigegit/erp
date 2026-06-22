import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  usePayrollRuns,
  usePayslips,
  useCreatePayrollRun,
  useCalculatePayrollRun,
  useApprovePayrollRun,
  usePostPayrollRun,
  useMarkPayrollRunPaid,
} from '../../hooks/hr'
import type { PayrollRun, Payslip } from '../../types/hr'

const MONTHS = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec']

const runSchema = z.object({
  periodYear: z.string().min(1),
  periodMonth: z.string().min(1),
  runType: z.enum(['monthly', 'daily_wage']),
})
type RunForm = z.infer<typeof runSchema>

function fmt(n: number | null | undefined) {
  if (n == null) return '—'
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2 })
}

function RunStatusBadge({ status }: { status: string }) {
  const map: Record<string, string> = {
    draft: 'bg-gray-100 text-gray-600',
    approved: 'bg-blue-100 text-blue-700',
    posted: 'bg-green-100 text-green-700',
    paid: 'bg-emerald-100 text-emerald-700',
  }
  return (
    <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${map[status] ?? 'bg-gray-100 text-gray-600'}`}>
      {status}
    </span>
  )
}

function Stepper({ status }: { status: string }) {
  const steps = [
    { key: 'draft', label: 'Created' },
    { key: 'calculated', label: 'Calculated' },
    { key: 'approved', label: 'Approved' },
    { key: 'posted', label: 'Posted' },
    { key: 'paid', label: 'Paid' },
  ]
  const statusOrder: Record<string, number> = {
    draft: 0,
    approved: 2,
    posted: 3,
    paid: 4,
  }
  const current = statusOrder[status] ?? 0

  return (
    <div className="flex items-center gap-0">
      {steps.map((s, i) => {
        const done = i < current
        const active = i === current
        return (
          <div key={s.key} className="flex items-center">
            <div className="flex flex-col items-center">
              <div className={`w-7 h-7 rounded-full flex items-center justify-center text-xs font-bold ${
                done ? 'bg-indigo-600 text-white' : active ? 'bg-indigo-100 text-indigo-700 ring-2 ring-indigo-500' : 'bg-gray-200 text-gray-400'
              }`}>
                {done ? '✓' : i + 1}
              </div>
              <span className={`text-xs mt-1 ${active ? 'text-indigo-600 font-medium' : done ? 'text-indigo-400' : 'text-gray-400'}`}>
                {s.label}
              </span>
            </div>
            {i < steps.length - 1 && (
              <div className={`h-px w-8 mb-4 ${i < current ? 'bg-indigo-600' : 'bg-gray-200'}`} />
            )}
          </div>
        )
      })}
    </div>
  )
}

export default function PayrollPage() {
  const now = new Date()
  const [selectedRunId, setSelectedRunId] = useState<string | null>(null)
  const [showCreate, setShowCreate] = useState(false)
  const [filterYear, setFilterYear] = useState(now.getFullYear())
  const [filterMonth, setFilterMonth] = useState(0) // 0 = all

  const { data: runs = [], isLoading: runsLoading } = usePayrollRuns()
  const { data: payslips = [], isLoading: payslipsLoading } = usePayslips(selectedRunId ?? '')

  const createRun = useCreatePayrollRun()
  const calculateRun = useCalculatePayrollRun()
  const approveRun = useApprovePayrollRun()
  const postRun = usePostPayrollRun()
  const markPaid = useMarkPayrollRunPaid()

  const { register, handleSubmit, reset } = useForm<RunForm>({
    resolver: zodResolver(runSchema),
    defaultValues: {
      periodYear: String(now.getFullYear()),
      periodMonth: String(now.getMonth() + 1),
      runType: 'monthly',
    },
  })

  const filteredRuns = runs.filter(r => {
    if (r.periodYear !== filterYear) return false
    if (filterMonth !== 0 && r.periodMonth !== filterMonth) return false
    return true
  })

  const selectedRun = runs.find(r => r.id === selectedRunId) ?? null
  const hasPayslips = payslips.length > 0

  function onCreateRun(values: RunForm) {
    createRun.mutate({
      periodYear: Number(values.periodYear),
      periodMonth: Number(values.periodMonth),
      runType: values.runType,
    }, {
      onSuccess: (run) => {
        setShowCreate(false)
        reset()
        setSelectedRunId(run.id)
      },
    })
  }

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Payroll</h1>
        <button
          onClick={() => { setShowCreate(true); reset() }}
          className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700"
        >
          + New Payroll Run
        </button>
      </div>

      <div className="grid grid-cols-12 gap-6">
        {/* Left — Runs list */}
        <div className="col-span-4">
          <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
            {/* Filters */}
            <div className="p-3 border-b border-gray-200 flex gap-2">
              <select
                value={filterYear}
                onChange={e => setFilterYear(Number(e.target.value))}
                className="border rounded-lg px-2 py-1.5 text-sm flex-1"
              >
                {[now.getFullYear() - 1, now.getFullYear()].map(y => (
                  <option key={y} value={y}>{y}</option>
                ))}
              </select>
              <select
                value={filterMonth}
                onChange={e => setFilterMonth(Number(e.target.value))}
                className="border rounded-lg px-2 py-1.5 text-sm flex-1"
              >
                <option value={0}>All</option>
                {MONTHS.map((m, i) => <option key={i} value={i + 1}>{m}</option>)}
              </select>
            </div>

            {runsLoading ? (
              <div className="py-8 text-center text-sm text-gray-500">Loading…</div>
            ) : filteredRuns.length === 0 ? (
              <div className="py-8 text-center text-sm text-gray-400">No payroll runs</div>
            ) : (
              <div className="divide-y divide-gray-100">
                {filteredRuns.map((run: PayrollRun) => (
                  <button
                    key={run.id}
                    onClick={() => setSelectedRunId(run.id)}
                    className={`w-full text-left p-3 hover:bg-gray-50 transition-colors ${
                      selectedRunId === run.id ? 'bg-indigo-50 border-l-4 border-indigo-500' : ''
                    }`}
                  >
                    <div className="flex items-center justify-between mb-1">
                      <span className="font-medium text-sm text-gray-900">{run.runNumber}</span>
                      <RunStatusBadge status={run.status} />
                    </div>
                    <div className="text-xs text-gray-500">
                      {MONTHS[run.periodMonth - 1]} {run.periodYear} — {run.runType === 'monthly' ? 'Monthly' : 'Daily Wage'}
                    </div>
                    {run.totalNet != null && (
                      <div className="text-xs text-gray-600 mt-0.5">
                        Net: LKR {fmt(run.totalNet)}
                      </div>
                    )}
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Right — Run detail */}
        <div className="col-span-8">
          {!selectedRun ? (
            <div className="bg-white rounded-xl border border-dashed border-gray-300 p-12 text-center text-gray-400">
              <p className="text-sm">Select a payroll run from the list, or create a new one.</p>
            </div>
          ) : (
            <div className="space-y-4">
              {/* Run header */}
              <div className="bg-white rounded-xl border border-gray-200 p-5">
                <div className="flex items-start justify-between mb-4">
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">{selectedRun.runNumber}</h2>
                    <p className="text-sm text-gray-500">
                      {MONTHS[selectedRun.periodMonth - 1]} {selectedRun.periodYear} &middot;{' '}
                      {selectedRun.runType === 'monthly' ? 'Monthly Payroll' : 'Daily Wage Payroll'}
                    </p>
                  </div>
                  <RunStatusBadge status={selectedRun.status} />
                </div>

                <Stepper status={selectedRun.status} />

                {/* Totals */}
                {selectedRun.totalGross != null && (
                  <div className="grid grid-cols-4 gap-3 mt-4 pt-4 border-t border-gray-100">
                    <div>
                      <div className="text-xs text-gray-500 mb-0.5">Gross</div>
                      <div className="font-semibold text-sm">LKR {fmt(selectedRun.totalGross)}</div>
                    </div>
                    <div>
                      <div className="text-xs text-gray-500 mb-0.5">EPF (Emp+Er)</div>
                      <div className="font-semibold text-sm">
                        LKR {fmt((selectedRun.totalEpfEmployee ?? 0) + (selectedRun.totalEpfEmployer ?? 0))}
                      </div>
                    </div>
                    <div>
                      <div className="text-xs text-gray-500 mb-0.5">ETF</div>
                      <div className="font-semibold text-sm">LKR {fmt(selectedRun.totalEtf)}</div>
                    </div>
                    <div>
                      <div className="text-xs text-gray-500 mb-0.5">Net Pay</div>
                      <div className="font-bold text-base text-indigo-700">LKR {fmt(selectedRun.totalNet)}</div>
                    </div>
                  </div>
                )}

                {/* Action buttons */}
                <div className="flex flex-wrap gap-2 mt-4">
                  {selectedRun.status === 'draft' && !hasPayslips && (
                    <button
                      onClick={() => calculateRun.mutate(selectedRun.id)}
                      disabled={calculateRun.isPending}
                      className="px-4 py-2 bg-amber-600 text-white rounded-lg text-sm font-medium hover:bg-amber-700 disabled:opacity-50"
                    >
                      {calculateRun.isPending ? 'Calculating…' : 'Calculate Payroll'}
                    </button>
                  )}
                  {selectedRun.status === 'draft' && hasPayslips && (
                    <>
                      <button
                        onClick={() => calculateRun.mutate(selectedRun.id)}
                        disabled={calculateRun.isPending}
                        className="px-4 py-2 border border-gray-300 text-gray-700 rounded-lg text-sm font-medium hover:bg-gray-50 disabled:opacity-50"
                      >
                        Recalculate
                      </button>
                      <button
                        onClick={() => approveRun.mutate(selectedRun.id)}
                        disabled={approveRun.isPending}
                        className="px-4 py-2 bg-green-600 text-white rounded-lg text-sm font-medium hover:bg-green-700 disabled:opacity-50"
                      >
                        {approveRun.isPending ? 'Approving…' : 'Approve Run'}
                      </button>
                    </>
                  )}
                  {selectedRun.status === 'approved' && (
                    <button
                      onClick={() => postRun.mutate(selectedRun.id)}
                      disabled={postRun.isPending}
                      className="px-4 py-2 bg-blue-600 text-white rounded-lg text-sm font-medium hover:bg-blue-700 disabled:opacity-50"
                    >
                      {postRun.isPending ? 'Posting…' : 'Post to Finance'}
                    </button>
                  )}
                  {selectedRun.status === 'posted' && (
                    <button
                      onClick={() => markPaid.mutate(selectedRun.id)}
                      disabled={markPaid.isPending}
                      className="px-4 py-2 bg-emerald-600 text-white rounded-lg text-sm font-medium hover:bg-emerald-700 disabled:opacity-50"
                    >
                      {markPaid.isPending ? 'Updating…' : 'Mark as Paid'}
                    </button>
                  )}
                  {(selectedRun.status === 'posted' || selectedRun.status === 'paid') && (
                    <a
                      href={`/api/hr/payroll-runs/${selectedRun.id}/bank-file`}
                      className="px-4 py-2 border border-gray-300 text-gray-700 rounded-lg text-sm font-medium hover:bg-gray-50"
                    >
                      Download Bank File (CSV)
                    </a>
                  )}
                  {hasPayslips && (
                    <a
                      href={`/api/hr/payroll-runs/${selectedRun.id}/payslips/export`}
                      className="px-4 py-2 border border-gray-300 text-gray-700 rounded-lg text-sm font-medium hover:bg-gray-50"
                    >
                      Export Payslips (Excel)
                    </a>
                  )}
                </div>
              </div>

              {/* Payslips table */}
              {hasPayslips && (
                <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
                  <div className="p-4 border-b border-gray-200">
                    <h3 className="font-semibold text-gray-800">Payslips ({payslips.length})</h3>
                  </div>
                  {payslipsLoading ? (
                    <div className="py-8 text-center text-gray-500">Loading payslips…</div>
                  ) : (
                    <div className="overflow-x-auto">
                      <table className="w-full">
                        <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
                          <tr>
                            <th className="py-2 px-3 text-left">Emp #</th>
                            <th className="py-2 px-3 text-left">Name</th>
                            <th className="py-2 px-3 text-center">Days</th>
                            <th className="py-2 px-3 text-right">Gross</th>
                            <th className="py-2 px-3 text-right">Deductions</th>
                            <th className="py-2 px-3 text-right">Net Pay</th>
                            <th className="py-2 px-3 text-left">Bank / Account</th>
                            <th className="py-2 px-3 text-left">Payslip</th>
                          </tr>
                        </thead>
                        <tbody>
                          {payslips.map((slip: Payslip) => (
                            <tr key={slip.id} className="border-t hover:bg-gray-50">
                              <td className="py-2 px-3 text-sm font-mono text-gray-600">{slip.empNumber}</td>
                              <td className="py-2 px-3 text-sm font-medium">{slip.empName}</td>
                              <td className="py-2 px-3 text-sm text-center">{slip.daysWorked ?? '—'}</td>
                              <td className="py-2 px-3 text-sm text-right">{fmt(slip.grossSalary)}</td>
                              <td className="py-2 px-3 text-sm text-right text-red-600">{fmt(slip.totalDeductions)}</td>
                              <td className="py-2 px-3 text-sm text-right font-semibold text-indigo-700">{fmt(slip.netSalary)}</td>
                              <td className="py-2 px-3 text-xs text-gray-500">
                                {slip.bankName ? `${slip.bankName} / ${slip.accountNumber}` : '—'}
                              </td>
                              <td className="py-2 px-3">
                                <a
                                  href={`/api/hr/payroll-runs/${selectedRun.id}/payslips/${slip.employeeId}/pdf`}
                                  target="_blank"
                                  rel="noopener noreferrer"
                                  className="text-xs text-indigo-600 hover:underline"
                                >
                                  View
                                </a>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                        <tfoot className="bg-gray-50 text-sm font-semibold border-t-2 border-gray-300">
                          <tr>
                            <td colSpan={3} className="py-2 px-3 text-right text-gray-600">Totals:</td>
                            <td className="py-2 px-3 text-right">{fmt(selectedRun.totalGross)}</td>
                            <td className="py-2 px-3 text-right text-red-600">
                              {fmt(
                                (selectedRun.totalEpfEmployee ?? 0) +
                                (selectedRun.totalEpfEmployer ?? 0) +
                                (selectedRun.totalEtf ?? 0) +
                                (selectedRun.totalAdvanceDeduction ?? 0)
                              )}
                            </td>
                            <td className="py-2 px-3 text-right text-indigo-700">{fmt(selectedRun.totalNet)}</td>
                            <td colSpan={2} />
                          </tr>
                        </tfoot>
                      </table>
                    </div>
                  )}
                </div>
              )}

              {selectedRun.status === 'draft' && !hasPayslips && (
                <div className="bg-white rounded-xl border border-dashed border-gray-300 p-8 text-center text-gray-400">
                  <p className="text-sm">Click <strong>Calculate Payroll</strong> to generate payslips for this period.</p>
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Create Run modal */}
      {showCreate && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-sm shadow-xl">
            <h2 className="text-lg font-bold mb-4">New Payroll Run</h2>
            <form onSubmit={handleSubmit(onCreateRun)} className="space-y-4">
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium mb-1">Year *</label>
                  <select {...register('periodYear')} className="w-full border rounded-lg px-3 py-2 text-sm">
                    {[now.getFullYear() - 1, now.getFullYear()].map(y => (
                      <option key={y} value={y}>{y}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-sm font-medium mb-1">Month *</label>
                  <select {...register('periodMonth')} className="w-full border rounded-lg px-3 py-2 text-sm">
                    {MONTHS.map((m, i) => <option key={i} value={i + 1}>{m}</option>)}
                  </select>
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium mb-1">Run Type *</label>
                <select {...register('runType')} className="w-full border rounded-lg px-3 py-2 text-sm">
                  <option value="monthly">Monthly (Permanent + Contract)</option>
                  <option value="daily_wage">Daily Wage (Casual)</option>
                </select>
              </div>
              <div className="flex gap-3 pt-2">
                <button
                  type="submit"
                  disabled={createRun.isPending}
                  className="flex-1 bg-indigo-600 text-white rounded-lg py-2 font-medium hover:bg-indigo-700 disabled:opacity-50"
                >
                  {createRun.isPending ? 'Creating…' : 'Create Run'}
                </button>
                <button
                  type="button"
                  onClick={() => { setShowCreate(false); reset() }}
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
