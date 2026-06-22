import apiClient from './client'
import type {
  Page,
  Employee,
  CreateEmployeeRequest,
  UpdateEmployeeRequest,
  AttendanceRecord,
  RecordAttendanceRequest,
  LeaveType,
  LeaveBalance,
  LeaveRequest,
  SubmitLeaveRequest,
  PayrollRun,
  Payslip,
  CreatePayrollRunRequest,
} from '../types/hr'

// ── Employees ─────────────────────────────────────────────────────────────────

export const listEmployees = (params: {
  search?: string
  type?: string
  status?: string
  projectSiteId?: string
  page?: number
  size?: number
}) =>
  apiClient.get<Page<Employee>>('/hr/employees', { params }).then(r => r.data)

export const getEmployee = (id: string) =>
  apiClient.get<Employee>(`/hr/employees/${id}`).then(r => r.data)

export const createEmployee = (data: CreateEmployeeRequest) =>
  apiClient.post<Employee>('/hr/employees', data).then(r => r.data)

export const updateEmployee = (id: string, data: UpdateEmployeeRequest) =>
  apiClient.put<Employee>(`/hr/employees/${id}`, data).then(r => r.data)

export const terminateEmployee = (id: string) =>
  apiClient.delete(`/hr/employees/${id}`)

// ── Attendance ─────────────────────────────────────────────────────────────────

export const getAttendance = (employeeId: string, from: string, to: string) =>
  apiClient
    .get<AttendanceRecord[]>('/hr/attendance', { params: { employeeId, from, to } })
    .then(r => r.data)

export const bulkRecordAttendance = (data: RecordAttendanceRequest[]) =>
  apiClient.post<AttendanceRecord[]>('/hr/attendance/bulk', data).then(r => r.data)

// ── Leave ─────────────────────────────────────────────────────────────────────

export const listLeaveTypes = () =>
  apiClient.get<LeaveType[]>('/hr/leave-types').then(r => r.data)

export const getLeaveBalance = (employeeId: string, year: number) =>
  apiClient
    .get<LeaveBalance[]>(`/hr/employees/${employeeId}/leave-balance`, { params: { year } })
    .then(r => r.data)

export const submitLeaveRequest = (data: SubmitLeaveRequest) =>
  apiClient.post<LeaveRequest>('/hr/leave-requests', data).then(r => r.data)

export const listLeaveRequests = (params: { status?: string; page?: number; size?: number }) =>
  apiClient.get<Page<LeaveRequest>>('/hr/leave-requests', { params }).then(r => r.data)

export const cancelLeaveRequest = (id: string) =>
  apiClient.post<LeaveRequest>(`/hr/leave-requests/${id}/cancel`).then(r => r.data)

export const approveInstance = (instanceId: string, comment = '') =>
  apiClient.post(`/approvals/${instanceId}/approve`, { comment })

export const rejectInstance = (instanceId: string, comment = '') =>
  apiClient.post(`/approvals/${instanceId}/reject`, { comment })

// ── Payroll ───────────────────────────────────────────────────────────────────

export const listPayrollRuns = () =>
  apiClient.get<PayrollRun[]>('/hr/payroll-runs').then(r => r.data)

export const getPayrollRun = (id: string) =>
  apiClient.get<PayrollRun>(`/hr/payroll-runs/${id}`).then(r => r.data)

export const createPayrollRun = (data: CreatePayrollRunRequest) =>
  apiClient.post<PayrollRun>('/hr/payroll-runs', data).then(r => r.data)

export const calculatePayrollRun = (id: string) =>
  apiClient.post<PayrollRun>(`/hr/payroll-runs/${id}/calculate`).then(r => r.data)

export const approvePayrollRun = (id: string) =>
  apiClient.post<PayrollRun>(`/hr/payroll-runs/${id}/approve`).then(r => r.data)

export const postPayrollRun = (id: string) =>
  apiClient.post<PayrollRun>(`/hr/payroll-runs/${id}/post`).then(r => r.data)

export const markPayrollRunPaid = (id: string) =>
  apiClient.post<PayrollRun>(`/hr/payroll-runs/${id}/mark-paid`).then(r => r.data)

export const getPayslips = (runId: string) =>
  apiClient.get<Payslip[]>(`/hr/payroll-runs/${runId}/payslips`).then(r => r.data)
