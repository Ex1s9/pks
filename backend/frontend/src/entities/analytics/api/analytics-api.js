import { api } from '../../../shared/api'

export const analyticsApi = { summary: signal => api('/analytics/summary', { signal }) }
