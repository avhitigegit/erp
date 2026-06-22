import { useState, useEffect, useRef } from 'react'
import toast from 'react-hot-toast'
import { useEmployees } from '../../hooks/hr'
import { useProjectSites } from '../../hooks/procurement'
import type { RecordAttendanceRequest } from '../../types/hr'
import * as hrApi from '../../api/hr'

type AttendanceStatus = 'present' | 'absent' | 'half_day' | 'on_leave' | 'holiday'

const STATUS_LABELS: Record<string, { short: string; color: string }> = {
  present:  { short: 'P',  color: 'bg-green-100 text-green-700 border-green-300' },
  absent:   { short: 'A',  color: 'bg-red-100 text-red-700 border-red-300' },
  half_day: { short: 'HL', color: 'bg-yellow-100 text-yellow-700 border-yellow-300' },
  on_leave: { short: 'L',  color: 'bg-blue-100 text-blue-700 border-blue-300' },
  holiday:  { short: 'H',  color: 'bg-purple-100 text-purple-700 border-purple-300' },
  '':       { short: '—',  color: 'bg-gray-50 text-gray-300 border-gray-200' },
}

const STATUS_CYCLE: AttendanceStatus[] = ['present', 'absent', 'half_day', 'on_leave']

function daysInMonth(year: number, month: number) {
  return new Date(year, month, 0).getDate()
}

function padDate(year: number, month: number, day: number) {
  return `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`
}

type GridMap = Record<string, Record<string, string>> // { [empId]: { [dateStr]: status } }

export default function AttendancePage() {
  const now = new Date()
  const [year, setYear] = useState(now.getFullYear())
  const [month, setMonth] = useState(now.getMonth() + 1)
  const [siteFilter, setSiteFilter] = useState('')
  const [gridData, setGridData] = useState<GridMap>({})
  const [pendingChanges, setPendingChanges] = useState<GridMap>({})
  const [loadingGrid, setLoadingGrid] = useState(false)
  const [editCell, setEditCell] = useState<{ empId: string; date: string } | null>(null)
  const editRef = useRef<HTMLDivElement>(null)

  const { data: employeesPage } = useEmployees({
    projectSiteId: siteFilter || undefined,
    status: 'active',
    size: 50,
    page: 0,
  })
  const { data: sites = [] } = useProjectSites()
  const employees = employeesPage?.content ?? []
  const totalDays = daysInMonth(year, month)
  const days = Array.from({ length: totalDays }, (_, i) => i + 1)

  // Load attendance for all employees when month/year/site changes
  useEffect(() => {
    if (employees.length === 0) { setGridData({}); setPendingChanges({}); return }
    setLoadingGrid(true)
    const from = padDate(year, month, 1)
    const to = padDate(year, month, totalDays)

    Promise.all(
      employees.map(emp =>
        hrApi.getAttendance(emp.id, from, to)
          .then(records => ({ empId: emp.id, records }))
          .catch(() => ({ empId: emp.id, records: [] }))
      )
    ).then(results => {
      const map: GridMap = {}
      results.forEach(({ empId, records }) => {
        map[empId] = {}
        records.forEach(r => { map[empId][r.attendanceDate] = r.status })
      })
      setGridData(map)
      setPendingChanges({})
      setLoadingGrid(false)
    })
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [employees.length, year, month, siteFilter])

  // Close edit popup on outside click
  useEffect(() => {
    function handle(e: MouseEvent) {
      if (editRef.current && !editRef.current.contains(e.target as Node)) {
        setEditCell(null)
      }
    }
    if (editCell) document.addEventListener('mousedown', handle)
    return () => document.removeEventListener('mousedown', handle)
  }, [editCell])

  function getStatus(empId: string, dateStr: string): string {
    return pendingChanges[empId]?.[dateStr] ?? gridData[empId]?.[dateStr] ?? ''
  }

  function isPending(empId: string, dateStr: string) {
    return pendingChanges[empId]?.[dateStr] !== undefined
  }

  function setStatus(empId: string, dateStr: string, status: string) {
    setPendingChanges(prev => ({
      ...prev,
      [empId]: { ...(prev[empId] ?? {}), [dateStr]: status },
    }))
    setEditCell(null)
  }

  async function bulkSave() {
    const requests: RecordAttendanceRequest[] = []
    Object.entries(pendingChanges).forEach(([empId, dates]) => {
      Object.entries(dates).forEach(([dateStr, status]) => {
        if (status) requests.push({ employeeId: empId, attendanceDate: dateStr, status })
      })
    })
    if (requests.length === 0) { toast('No changes to save'); return }
    try {
      await hrApi.bulkRecordAttendance(requests)
      setGridData(prev => {
        const next = { ...prev }
        Object.entries(pendingChanges).forEach(([empId, dates]) => {
          next[empId] = { ...(next[empId] ?? {}), ...dates }
        })
        return next
      })
      setPendingChanges({})
      toast.success(`Saved ${requests.length} attendance record(s)`)
    } catch {
      toast.error('Failed to save attendance')
    }
  }

  function summaryFor(empId: string) {
    const map: Record<string, number> = {}
    days.forEach(d => {
      const s = getStatus(empId, padDate(year, month, d))
      if (s) map[s] = (map[s] ?? 0) + 1
    })
    return map
  }

  const pendingCount = Object.values(pendingChanges).reduce(
    (sum, dates) => sum + Object.keys(dates).length, 0
  )

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Attendance</h1>
        <div className="flex items-center gap-3">
          {pendingCount > 0 && (
            <span className="text-sm text-amber-600 font-medium">{pendingCount} unsaved change(s)</span>
          )}
          <button
            onClick={bulkSave}
            disabled={pendingCount === 0}
            className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-medium hover:bg-indigo-700 disabled:opacity-40"
          >
            Bulk Save
          </button>
          <a
            href={`/api/hr/attendance/export?year=${year}&month=${month}`}
            className="px-4 py-2 border border-gray-300 rounded-lg text-sm font-medium text-gray-700 hover:bg-gray-50"
          >
            Export Excel
          </a>
        </div>
      </div>

      {/* Filters */}
      <div className="flex flex-wrap gap-3 mb-4">
        <select
          value={year}
          onChange={e => setYear(Number(e.target.value))}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          {[now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1].map(y => (
            <option key={y} value={y}>{y}</option>
          ))}
        </select>
        <select
          value={month}
          onChange={e => setMonth(Number(e.target.value))}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          {Array.from({ length: 12 }, (_, i) => (
            <option key={i + 1} value={i + 1}>
              {new Date(2000, i, 1).toLocaleString('default', { month: 'long' })}
            </option>
          ))}
        </select>
        <select
          value={siteFilter}
          onChange={e => setSiteFilter(e.target.value)}
          className="border rounded-lg px-3 py-2 text-sm"
        >
          <option value="">All Sites</option>
          {sites.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
        </select>

        {/* Legend */}
        <div className="flex items-center gap-2 ml-4">
          {Object.entries(STATUS_LABELS).filter(([k]) => k !== '').map(([k, v]) => (
            <span key={k} className={`text-xs px-1.5 py-0.5 rounded border font-medium ${v.color}`}>
              {v.short}
            </span>
          ))}
          <span className="text-xs text-gray-400">= P/A/HL/L/H</span>
        </div>
      </div>

      {/* Grid */}
      {employees.length === 0 ? (
        <div className="bg-white rounded-xl border border-dashed border-gray-300 p-12 text-center text-gray-400">
          <p className="text-sm">No active employees found for the selected site.</p>
        </div>
      ) : (
        <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="text-xs border-collapse w-full">
              <thead className="bg-gray-50 sticky top-0">
                <tr>
                  <th className="py-2 px-3 text-left font-semibold text-gray-700 whitespace-nowrap sticky left-0 bg-gray-50 z-10 border-r border-gray-200 min-w-[140px]">
                    Employee
                  </th>
                  {days.map(d => (
                    <th key={d} className="py-2 px-1 text-center font-medium text-gray-500 w-9">
                      {d}
                    </th>
                  ))}
                  <th className="py-2 px-3 text-center font-semibold text-gray-700 whitespace-nowrap border-l border-gray-200">
                    Summary
                  </th>
                </tr>
              </thead>
              <tbody>
                {loadingGrid ? (
                  <tr>
                    <td colSpan={totalDays + 2} className="py-8 text-center text-gray-500">
                      Loading attendance data…
                    </td>
                  </tr>
                ) : employees.map(emp => {
                  const summary = summaryFor(emp.id)
                  return (
                    <tr key={emp.id} className="border-t hover:bg-gray-50/50">
                      <td className="py-1.5 px-3 sticky left-0 bg-white border-r border-gray-200 z-10 font-medium text-gray-800 whitespace-nowrap">
                        <div>{emp.fullName}</div>
                        <div className="text-gray-400 font-normal">{emp.empNumber}</div>
                      </td>
                      {days.map(d => {
                        const dateStr = padDate(year, month, d)
                        const status = getStatus(emp.id, dateStr)
                        const pending = isPending(emp.id, dateStr)
                        const { short, color } = STATUS_LABELS[status] ?? STATUS_LABELS['']
                        const isEditing = editCell?.empId === emp.id && editCell?.date === dateStr
                        return (
                          <td key={d} className="py-1 px-0.5 text-center relative">
                            <button
                              onClick={() => setEditCell(isEditing ? null : { empId: emp.id, date: dateStr })}
                              className={`w-8 h-7 rounded text-xs font-bold border transition-all ${color} ${
                                pending ? 'ring-2 ring-amber-400' : ''
                              } hover:scale-110`}
                              title={dateStr}
                            >
                              {short}
                            </button>
                            {isEditing && (
                              <div
                                ref={editRef}
                                className="absolute z-20 top-full mt-1 left-1/2 -translate-x-1/2 bg-white border border-gray-200 rounded-lg shadow-lg overflow-hidden"
                              >
                                {STATUS_CYCLE.map(s => (
                                  <button
                                    key={s}
                                    onClick={() => setStatus(emp.id, dateStr, s)}
                                    className={`block w-full text-left px-3 py-1.5 text-xs hover:bg-gray-100 font-medium ${
                                      status === s ? 'bg-indigo-50 text-indigo-700' : ''
                                    }`}
                                  >
                                    <span className={`inline-block w-5 text-center rounded px-0.5 mr-2 ${STATUS_LABELS[s].color}`}>
                                      {STATUS_LABELS[s].short}
                                    </span>
                                    {s.replace('_', ' ')}
                                  </button>
                                ))}
                                <button
                                  onClick={() => setStatus(emp.id, dateStr, '')}
                                  className="block w-full text-left px-3 py-1.5 text-xs text-gray-400 hover:bg-gray-100"
                                >
                                  — clear —
                                </button>
                              </div>
                            )}
                          </td>
                        )
                      })}
                      <td className="py-1.5 px-3 border-l border-gray-200 whitespace-nowrap text-gray-600">
                        {Object.entries(summary).map(([s, count]) => (
                          <span key={s} className={`inline-flex items-center gap-0.5 mr-1 text-xs px-1 py-0.5 rounded ${STATUS_LABELS[s]?.color ?? ''}`}>
                            {STATUS_LABELS[s]?.short ?? s} {count}
                          </span>
                        ))}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  )
}
