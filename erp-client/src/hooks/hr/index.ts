import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import toast from 'react-hot-toast'
import * as api from '../../api/hr'
import type {
  CreateEmployeeRequest,
  UpdateEmployeeRequest,
  SubmitLeaveRequest,
  CreatePayrollRunRequest,
} from '../../types/hr'

// ── Employees ─────────────────────────────────────────────────────────────────

export function useEmployees(params: {
  search?: string
  type?: string
  status?: string
  projectSiteId?: string
  page?: number
  size?: number
}) {
  return useQuery({
    queryKey: ['employees', params],
    queryFn: () => api.listEmployees(params),
  })
}

export function useEmployee(id: string) {
  return useQuery({
    queryKey: ['employee', id],
    queryFn: () => api.getEmployee(id),
    enabled: !!id,
  })
}

export function useCreateEmployee() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateEmployeeRequest) => api.createEmployee(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['employees'] })
      toast.success('Employee created')
    },
    onError: () => toast.error('Failed to create employee'),
  })
}

export function useUpdateEmployee() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateEmployeeRequest }) =>
      api.updateEmployee(id, data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['employees'] })
      toast.success('Employee updated')
    },
    onError: () => toast.error('Failed to update employee'),
  })
}

export function useTerminateEmployee() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.terminateEmployee(id),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['employees'] })
      toast.success('Employee terminated')
    },
    onError: () => toast.error('Failed to terminate employee'),
  })
}

// ── Leave ─────────────────────────────────────────────────────────────────────

export function useLeaveTypes() {
  return useQuery({
    queryKey: ['leave-types'],
    queryFn: api.listLeaveTypes,
    staleTime: 5 * 60 * 1000,
  })
}

export function useLeaveBalance(employeeId: string, year: number) {
  return useQuery({
    queryKey: ['leave-balance', employeeId, year],
    queryFn: () => api.getLeaveBalance(employeeId, year),
    enabled: !!employeeId,
  })
}

export function useLeaveRequests(
  params: { status?: string; page?: number; size?: number },
) {
  return useQuery({
    queryKey: ['leave-requests', params],
    queryFn: () => api.listLeaveRequests(params),
  })
}

export function useSubmitLeaveRequest() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: SubmitLeaveRequest) => api.submitLeaveRequest(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['leave-requests'] })
      void qc.invalidateQueries({ queryKey: ['leave-balance'] })
      toast.success('Leave request submitted')
    },
    onError: () => toast.error('Failed to submit leave request'),
  })
}

export function useCancelLeaveRequest() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.cancelLeaveRequest(id),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['leave-requests'] })
      toast.success('Leave request cancelled')
    },
    onError: () => toast.error('Failed to cancel request'),
  })
}

export function useApproveLeaveRequest() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ instanceId, comment }: { instanceId: string; comment?: string }) =>
      api.approveInstance(instanceId, comment),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['leave-requests'] })
      toast.success('Leave request approved')
    },
    onError: () => toast.error('Failed to approve'),
  })
}

export function useRejectLeaveRequest() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ instanceId, comment }: { instanceId: string; comment?: string }) =>
      api.rejectInstance(instanceId, comment),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['leave-requests'] })
      toast.success('Leave request rejected')
    },
    onError: () => toast.error('Failed to reject'),
  })
}

// ── Payroll ───────────────────────────────────────────────────────────────────

export function usePayrollRuns() {
  return useQuery({
    queryKey: ['payroll-runs'],
    queryFn: api.listPayrollRuns,
  })
}

export function usePayrollRun(id: string) {
  return useQuery({
    queryKey: ['payroll-run', id],
    queryFn: () => api.getPayrollRun(id),
    enabled: !!id,
  })
}

export function useCreatePayrollRun() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: CreatePayrollRunRequest) => api.createPayrollRun(data),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['payroll-runs'] })
      toast.success('Payroll run created')
    },
    onError: () => toast.error('Failed to create payroll run'),
  })
}

export function useCalculatePayrollRun() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.calculatePayrollRun(id),
    onSuccess: (_, id) => {
      void qc.invalidateQueries({ queryKey: ['payroll-run', id] })
      void qc.invalidateQueries({ queryKey: ['payroll-runs'] })
      toast.success('Payroll calculated')
    },
    onError: () => toast.error('Calculation failed'),
  })
}

export function useApprovePayrollRun() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.approvePayrollRun(id),
    onSuccess: (_, id) => {
      void qc.invalidateQueries({ queryKey: ['payroll-run', id] })
      void qc.invalidateQueries({ queryKey: ['payroll-runs'] })
      toast.success('Payroll run approved')
    },
    onError: () => toast.error('Failed to approve'),
  })
}

export function usePostPayrollRun() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.postPayrollRun(id),
    onSuccess: (_, id) => {
      void qc.invalidateQueries({ queryKey: ['payroll-run', id] })
      void qc.invalidateQueries({ queryKey: ['payroll-runs'] })
      toast.success('Payroll run posted to finance')
    },
    onError: () => toast.error('Failed to post'),
  })
}

export function useMarkPayrollRunPaid() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api.markPayrollRunPaid(id),
    onSuccess: (_, id) => {
      void qc.invalidateQueries({ queryKey: ['payroll-run', id] })
      void qc.invalidateQueries({ queryKey: ['payroll-runs'] })
      toast.success('Payroll marked as paid')
    },
    onError: () => toast.error('Failed to mark as paid'),
  })
}

export function usePayslips(runId: string) {
  return useQuery({
    queryKey: ['payslips', runId],
    queryFn: () => api.getPayslips(runId),
    enabled: !!runId,
  })
}
