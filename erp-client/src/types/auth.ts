export interface User {
  id: string
  username: string
  companyId: string
  permissions: string[]
}

export interface LoginCredentials {
  username: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  userId: string
  username: string
  companyId: string
  permissions: string[]
}
