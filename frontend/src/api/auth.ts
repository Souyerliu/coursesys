import http from './http'
import type { UserInfo } from '@/utils/constants'

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  tokenType: string
  expiresAt: string
  user: UserInfo
}

export function login(data: LoginRequest): Promise<LoginResponse> {
  return http.post('/auth/login', data) as unknown as Promise<LoginResponse>
}

export function fetchMe(): Promise<UserInfo> {
  return http.get('/auth/me') as unknown as Promise<UserInfo>
}