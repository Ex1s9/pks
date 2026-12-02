import { api } from '../../../shared/api'

export const zoneApi = {
  list: (includeDisabled, signal) => api(`/zones?includeDisabled=${includeDisabled}`, { signal }),
  save: (item, body) => api(item ? `/zones/${item.id}` : '/zones', {
    method: item ? 'PUT' : 'POST', body,
  }),
  toggle: item => api(`/zones/${item.id}/${item.enabled ? 'disable' : 'enable'}`, { method: 'POST' }),
}
