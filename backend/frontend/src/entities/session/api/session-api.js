import { api } from '../../../shared/api'

export const sessionApi = {
  me: () => api('/auth/me'),
  login: (email, password) => api('/auth/login', { method: 'POST', body: { email, password } }),
  logout: refreshToken => api('/auth/logout', { method: 'POST', body: { refreshToken } }),
  changePassword: (currentPassword, newPassword) => api('/auth/password', {
    method: 'POST', body: { currentPassword, newPassword },
  }),
}
