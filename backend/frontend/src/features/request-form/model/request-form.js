export function createRequestForm(item) {
  return {
    justification: item?.justification || '', status: item?.status || 'NEW',
    accessDays: item?.accessDays || 1, urgent: item?.urgent || false,
    requesterId: item?.requester?.id || '', recipientId: item?.recipient?.id || '',
    approverId: item?.approver?.id || '', zoneIds: item?.zones?.map(zone => zone.id) || [],
    tags: item?.tags?.join(', ') || '', version: item?.version,
  }
}

export function toRequestBody(form) {
  return {
    ...form,
    accessDays: Number(form.accessDays),
    requesterId: Number(form.requesterId),
    recipientId: Number(form.recipientId),
    approverId: form.approverId ? Number(form.approverId) : null,
    zoneIds: form.zoneIds.map(Number),
    tags: form.tags.split(',').map(tag => tag.trim()).filter(Boolean),
  }
}
