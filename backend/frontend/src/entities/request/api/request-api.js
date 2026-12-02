import { api, downloadFile, queryString } from '../../../shared/api'

export const requestApi = {
  list: (filters, signal) => api(`/requests?${queryString(filters)}`, { signal }),
  get: (id, signal) => api(`/requests/${id}`, { signal }),
  save: (item, body) => api(item ? `/requests/${item.id}` : '/requests', {
    method: item ? 'PUT' : 'POST', body,
  }),
  action: (id, path, method = 'POST') => api(`/requests/${id}${path}`, { method }),
  bulk: body => api('/requests/bulk', { method: 'POST', body }),
  export: filters => downloadFile(`/requests/export?${queryString(filters)}`, 'requests.csv'),
  preview: file => {
    const body = new FormData()
    body.append('file', file)
    return api('/requests/import/preview', { method: 'POST', body })
  },
  import: body => api('/requests/import/apply', { method: 'POST', body }),
  notes: (id, signal) => api(`/requests/${id}/notes`, { signal }),
  saveNote: (requestId, note, body) => api(note
    ? `/requests/${requestId}/notes/${note.id}` : `/requests/${requestId}/notes`, {
    method: note ? 'PUT' : 'POST', body,
  }),
  deleteNote: (requestId, id) => api(`/requests/${requestId}/notes/${id}`, { method: 'DELETE' }),
}
