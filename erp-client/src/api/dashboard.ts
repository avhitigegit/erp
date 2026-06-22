import apiClient from './client'
import type {
  ManagementDashboard,
  ProcurementDashboard,
  InventoryDashboard,
  FinanceDashboard,
  HrDashboard,
} from '../types/dashboard'

export const getManagementDashboard = () =>
  apiClient.get<ManagementDashboard>('/dashboard/management').then(r => r.data)

export const getProcurementDashboard = () =>
  apiClient.get<ProcurementDashboard>('/dashboard/procurement').then(r => r.data)

export const getInventoryDashboard = () =>
  apiClient.get<InventoryDashboard>('/dashboard/inventory').then(r => r.data)

export const getFinanceDashboard = () =>
  apiClient.get<FinanceDashboard>('/dashboard/finance').then(r => r.data)

export const getHrDashboard = () =>
  apiClient.get<HrDashboard>('/dashboard/hr').then(r => r.data)
