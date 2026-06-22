import axios from 'axios'
import type { LoginCredentials, LoginResponse } from '../types/auth'

// Use a plain axios instance to avoid circular dependency with apiClient
const raw = axios.create({ baseURL: '/api', headers: { 'Content-Type': 'application/json' } })

export async function loginApi(credentials: LoginCredentials): Promise<LoginResponse> {
  const { data } = await raw.post<LoginResponse>('/auth/login', credentials)
  return data
}

export async function refreshApi(refreshToken: string): Promise<LoginResponse> {
  const { data } = await raw.post<LoginResponse>('/auth/refresh', { refreshToken })
  return data
}

export async function logoutApi(refreshToken: string): Promise<void> {
  await raw.post('/auth/logout', { refreshToken })
}
