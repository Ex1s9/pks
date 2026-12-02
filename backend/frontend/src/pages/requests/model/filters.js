export const defaultFilters = {
  search: '', status: '', priority: '', urgent: '', archived: false,
  zoneId: '', tag: '', accessDaysMin: '', accessDaysMax: '',
  accessDaysOp: '', accessDaysValue: '', page: 0, size: 20, sort: 'createdAt,desc',
}

export function toRequestQuery(filters) {
  if (filters.accessDaysOp && filters.accessDaysValue !== '') return filters
  return { ...filters, accessDaysOp: '', accessDaysValue: '' }
}
