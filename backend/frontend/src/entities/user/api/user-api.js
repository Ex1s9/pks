import { api } from '../../../shared/api'

export const userApi = {
  list: (page, signal) => api(`/admin/users?page=${page}&size=20`, { signal }),
  save: (item, body) => api(item ? `/admin/users/${item.id}` : '/admin/users', {
    method: item ? 'PUT' : 'POST', body,
  }),
  resetPassword: id => api(`/admin/users/${id}/reset-password`, { method: 'POST' }),
}
