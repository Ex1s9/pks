import './auth.css'
import { useState } from 'react'
import { useAuth } from '../../../entities/session'
import { ErrorBox } from '../../../shared/ui'

export function PasswordChangeForm() {
  const { changePassword, logout } = useAuth()
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setError(null)
    if (form.newPassword !== form.confirm) {
      setError(new Error('Новые пароли не совпадают'))
      return
    }
    setBusy(true)
    try {
      await changePassword(form.currentPassword, form.newPassword)
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="auth-card" onSubmit={submit}>
      <h1>Смена пароля</h1>
      <p className="muted">Минимум 8 символов, заглавная и строчная латинские буквы, цифра.</p>
      <label>Текущий пароль
        <input type="password" required autoComplete="current-password" value={form.currentPassword}
          onChange={event => setForm({ ...form, currentPassword: event.target.value })} />
      </label>
      <label>Новый пароль
        <input type="password" required minLength={8} autoComplete="new-password" value={form.newPassword}
          onChange={event => setForm({ ...form, newPassword: event.target.value })} />
      </label>
      <label>Повторите пароль
        <input type="password" required autoComplete="new-password" value={form.confirm}
          onChange={event => setForm({ ...form, confirm: event.target.value })} />
      </label>
      <ErrorBox error={error} />
      <button className="primary" disabled={busy}>{busy ? 'Сохраняем…' : 'Сменить пароль'}</button>
      <button type="button" className="link" onClick={logout}>Выйти</button>
    </form>
  )
}
