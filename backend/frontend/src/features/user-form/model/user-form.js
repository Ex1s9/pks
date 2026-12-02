export function createUserForm(item) {
  return {
    firstName: item?.firstName || '', lastName: item?.lastName || '',
    middleName: item?.middleName || '', email: item?.email || '',
    roles: item ? [...item.roles] : ['VIEWER'], enabled: item?.enabled ?? true,
    organizationalRoleName: '', temporaryPassword: '',
  }
}

export function toUserBody(form, isEditing) {
  const body = {
    firstName: form.firstName.trim(), lastName: form.lastName.trim(),
    middleName: form.middleName.trim() || null, email: form.email.trim(),
    roles: form.roles, enabled: form.enabled,
  }
  if (!isEditing) {
    body.organizationalRoleName = form.organizationalRoleName.trim()
    body.temporaryPassword = form.temporaryPassword || null
  }
  return body
}
