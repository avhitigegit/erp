import { useAuthStore } from '../store/authStore'

export function useAuth() {
  const user = useAuthStore((s) => s.user)
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated)
  const login = useAuthStore((s) => s.login)
  const logout = useAuthStore((s) => s.logout)

  function hasPermission(permission: string): boolean {
    if (!user) return false
    if (user.permissions.includes('platform:admin')) return true
    return user.permissions.includes(permission)
  }

  return { user, isAuthenticated, login, logout, hasPermission }
}
