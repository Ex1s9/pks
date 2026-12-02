import { useState } from 'react'
import { ErrorBox } from '../../../shared/ui'

export function TemporaryPassword({ password, onClose }) {
  const [copied, setCopied] = useState(false)
  const [error, setError] = useState(null)

  async function copy() {
    try {
      await navigator.clipboard.writeText(password)
      setCopied(true)
    } catch {
      setError(new Error('Не удалось скопировать пароль. Выделите и скопируйте его вручную.'))
    }
  }

  return <>
    <div className="temporary" role="status">
      <b>Временный пароль (показывается один раз):</b><code>{password}</code>
      <button onClick={copy}>{copied ? 'Скопировано' : 'Копировать'}</button>
      <button onClick={onClose}>Скрыть</button>
    </div>
    <ErrorBox error={error} />
  </>
}
