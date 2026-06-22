export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

// ── Employees ─────────────────────────────────────────────────────────────────

export interface Employee {
  id: string
  empNumber: string
  firstName: string
  lastName: string
  fullName: string
  nicNumber: string | null
  type: 'permanent' | 'contract' | 'casual_daily'
  designation: string | null
  department: string | null
  projectSiteId: string | null
  joinDate: string
  endDate: string | null
  bankName: string | null
  branch: string | null
  accountNumber: string | null
  basicSalary: number | null
  dailyRate: number | null
  epfNumber: string | null
  phone: string | null
  email: string | null
  emergencyContactName: string | null
  emergencyContactPhone: string | null
  status: string
  createdAt: string
}

export interface CreateEmployeeRequest {
  firstName: string
  lastName: string
  nicNumber?: string
  type: string
  designation?: string
  department?: string
  projectSiteId?: string
  joinDate: string
  endDate?: string
  bankName?: string
  branch?: string
  accountNumber?: string
  basicSalary?: number
  dailyRate?: number
  epfNumber?: string
  phone?: string
  email?: string
  emergencyContactName?: string
  emergencyContactPhone?: string
}

export type UpdateEmployeeRequest = Partial<CreateEmployeeRequest>

// ── Attendance ────────────────────────────────────────────────────────────────

export interface AttendanceRecord {
  id: string
  employeeId: string
  employeeName: string
  attendanceDate: string
  status: string
  inTime: string | null
  outTime: string | null
  overtimeHours: number
  source: string
  notes: string | null
}

export interface RecordAttendanceRequest {
  employeeId: string
  attendanceDate: string
  status: string
  inTime?: string
  outTime?: string
  overtimeHours?: number
  notes?: string
}

// ── Leave ─────────────────────────────────────────────────────────────────────

export interface LeaveType {
  id: string
  code: string
  name: string
  daysPerYear: number
  paid: boolean
  carryForward: boolean
}

export interface LeaveBalance {
  leaveTypeId: string
  leaveTypeCode: string
  leaveTypeName: string
  year: number
  entitled: number
  used: number
  remaining: number
}

export interface LeaveRequest {
  id: string
  requestNumber: string
  employeeId: string
  employeeName: string
  leaveTypeId: string
  leaveTypeName: string
  fromDate: string
  toDate: string
  daysRequested: number
  reason: string | null
  status: string
  approvalInstanceId: string | null
  createdAt: string
}

export interface SubmitLeaveRequest {
  employeeId: string
  leaveTypeId: string
  fromDate: string
  toDate: string
  reason?: string
}

// ── Payroll ───────────────────────────────────────────────────────────────────

export interface PayrollRun {
  id: string
  runNumber: string
  periodYear: number
  periodMonth: number
  runType: string
  status: string
  totalGross: number | null
  totalNet: number | null
  totalEpfEmployee: number | null
  totalEpfEmployer: number | null
  totalEtf: number | null
  totalAdvanceDeduction: number | null
  approvedAt: string | null
  postedAt: string | null
  createdAt: string
}

export interface PayslipLine {
  componentCode: string
  componentName: string
  componentType: string
  amount: number
  lineNumber: number
}

export interface Payslip {
  id: string
  employeeId: string
  empNumber: string
  empName: string
  periodYear: number
  periodMonth: number
  daysWorked: number | null
  otHours: number | null
  grossSalary: number
  totalDeductions: number
  netSalary: number
  epfEmployee: number | null
  epfEmployer: number | null
  etf: number | null
  advanceDeduction: number
  bankName: string | null
  branch: string | null
  accountNumber: string | null
  lines: PayslipLine[]
}

export interface CreatePayrollRunRequest {
  periodYear: number
  periodMonth: number
  runType: string
}
