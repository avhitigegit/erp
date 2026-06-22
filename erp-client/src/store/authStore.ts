import { create } from 'zustand'
import { loginApi, logoutApi } from '../api/auth'
import type { User, LoginCredentials } from '../types/auth'

interface AuthState {
  user: User | null
  accessToken: string | null
  isAuthenticated: boolean
  login: (credentials: LoginCredentials) => Promise<void>
  logout: () => Promise<void>
}

function loadUser(): User | null {
  try {
    const raw = sessionStorage.getItem('erp_user')
    return raw ? (JSON.parse(raw) as User) : null
  } catch {
    return null
  }
}

export const useAuthStore = create<AuthState>((set) => ({
  user: loadUser(),
  accessToken: localStorage.getItem('access_token'),
  isAuthenticated: !!localStorage.getItem('access_token'),

  login: async (credentials) => {
    const data = await loginApi(credentials)

    const user: User = {
      id: data.userId,
      username: data.username,
      companyId: data.companyId,
      permissions: data.permissions,
    }

    localStorage.setItem('access_token', data.accessToken)
    localStorage.setItem('refresh_token', data.refreshToken)
    sessionStorage.setItem('erp_user', JSON.stringify(user))

    set({ user, accessToken: data.accessToken, isAuthenticated: true })
  },

  logout: async () => {
    const refreshToken = localStorage.getItem('refresh_token')
    if (refreshToken) {
      try {
        await logoutApi(refreshToken)
      } catch {
        // Proceed with local logout even if API call fails
      }
    }

    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    sessionStorage.removeItem('erp_user')

    set({ user: null, accessToken: null, isAuthenticated: false })
  },
}))
