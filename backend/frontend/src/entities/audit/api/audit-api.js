import { api, queryString } from '../../../shared/api'

export const auditApi = {
  list: (filters, signal) => api(`/admin/audit?${queryString(filters)}`, { signal }),
}
