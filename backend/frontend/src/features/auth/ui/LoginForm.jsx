import './auth.css'
import { useState } from 'react'
import { useAuth } from '../../../entities/session'
import { ErrorBox } from '../../../shared/ui'

export function LoginForm() {
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await login(email, password)
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="auth-card" onSubmit={submit}>
      <div className="brand-mark">КД</div>
      <h1>Контроль доступа</h1>
      <p className="muted">Войдите в рабочую систему</p>
      <label>Электронная почта
        <input type="email" required autoComplete="username" autoFocus value={email}
          onChange={event => setEmail(event.target.value)} />
      </label>
      <label>Пароль
        <input type="password" required autoComplete="current-password" value={password}
          onChange={event => setPassword(event.target.value)} />
      </label>
      <ErrorBox error={error} />
      <button className="primary" disabled={busy}>{busy ? 'Входим…' : 'Войти'}</button>
      <details>
        <summary>Демонстрационные аккаунты</summary>
        <small>viewer@example.org / Viewer123!<br />operator@example.org / Operator123!</small>
      </details>
    </form>
  )
}
