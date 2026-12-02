import { useState } from 'react'
import { USER_ROLES, roleLabels, userApi } from '../../../entities/user'
import { ErrorBox } from '../../../shared/ui'
import { createUserForm, toUserBody } from '../model/user-form'

export function UserForm({ item, onSaved, onClose }) {
  const [form, setForm] = useState(() => createUserForm(item))
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const patch = values => setForm(current => ({ ...current, ...values }))

  function toggleRole(role) {
    patch({ roles: form.roles.includes(role)
      ? form.roles.filter(value => value !== role) : [...form.roles, role] })
  }

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const result = await userApi.save(item, toUserBody(form, Boolean(item)))
      onSaved(result.temporaryPassword)
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  return <form onSubmit={submit}>
    <div className="form-grid">
      <label>Имя<input required maxLength={50} value={form.firstName}
        onChange={event => patch({ firstName: event.target.value })} /></label>
      <label>Фамилия<input required maxLength={50} value={form.lastName}
        onChange={event => patch({ lastName: event.target.value })} /></label>
      <label>Отчество<input maxLength={50} value={form.middleName}
        onChange={event => patch({ middleName: event.target.value })} /></label>
      <label>Email<input type="email" required maxLength={254} value={form.email}
        onChange={event => patch({ email: event.target.value })} /></label>
      {!item && <>
        <label>Должность<input required maxLength={100} value={form.organizationalRoleName}
          onChange={event => patch({ organizationalRoleName: event.target.value })} /></label>
        <label>Временный пароль (можно пустым)
          <input type="password" minLength={8} maxLength={100} autoComplete="new-password" value={form.temporaryPassword}
            onChange={event => patch({ temporaryPassword: event.target.value })} />
        </label>
      </>}
      <fieldset className="span-2">
        <legend>Роли</legend>
        <div className="checks">{USER_ROLES.map(role => <label className="check" key={role}>
          <input type="checkbox" checked={form.roles.includes(role)} onChange={() => toggleRole(role)} />
          {roleLabels[role]}
        </label>)}</div>
      </fieldset>
      <label className="check"><input type="checkbox" checked={form.enabled}
        onChange={event => patch({ enabled: event.target.checked })} />Активен</label>
    </div>
    <ErrorBox error={error} />
    <div className="actions form-actions">
      <button type="button" onClick={onClose}>Отмена</button>
      <button className="primary" disabled={busy || !form.roles.length}>{busy ? 'Сохраняем…' : 'Сохранить'}</button>
    </div>
  </form>
}
