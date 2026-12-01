import { http } from './http'

export interface UserInfo {
  id: number
  username: string
  displayName: string
  roles: string[]
}

export interface LoginResponse {
  token: string
  expiresIn: number
  user: UserInfo
}

export async function login(username: string, password: string, rememberMe: boolean): Promise<LoginResponse> {
  const { data } = await http.post<LoginResponse>('/auth/login', { username, password, rememberMe })
  return data
}

export async function logout(): Promise<void> {
  await http.post('/auth/logout')
}

export async function me(): Promise<UserInfo> {
  const { data } = await http.get<UserInfo>('/auth/me')
  return data
}
