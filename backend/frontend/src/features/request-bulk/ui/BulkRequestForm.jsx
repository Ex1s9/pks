import { useState } from 'react'
import { REQUEST_STATUSES, requestApi, requestLabels } from '../../../entities/request'
import { ErrorBox } from '../../../shared/ui'

export function BulkRequestForm({ operation, ids, onSaved, onClose }) {
  const [status, setStatus] = useState('IN_PROGRESS')
  const [tag, setTag] = useState('')
  const [error, setError] = useState(null)
  const [result, setResult] = useState(null)
  const [busy, setBusy] = useState(false)
  const needsTag = operation === 'ADD_TAG' || operation === 'REMOVE_TAG'

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const response = await requestApi.bulk({ operation, ids, status, tag: tag.trim() })
      setResult(response)
      onSaved(response)
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  return <form onSubmit={submit}>
    <p>Выбрано заявок: {ids.length}</p>
    {operation === 'CHANGE_STATUS' && <label>Новый статус
      <select value={status} onChange={event => setStatus(event.target.value)}>
        {REQUEST_STATUSES.map(value => <option key={value} value={value}>{requestLabels[value]}</option>)}
      </select>
    </label>}
    {needsTag && <label>Тег<input required maxLength={64} value={tag}
      onChange={event => setTag(event.target.value)} /></label>}
    <ErrorBox error={error} />
    {result && <div role="status">
      <p className="success">Обработано: {result.successes.length}</p>
      {result.errors.map(item => <div className="error" key={item.id}>{item.id}: {item.error}</div>)}
    </div>}
    <div className="actions form-actions">
      <button type="button" onClick={onClose}>{result ? 'Закрыть' : 'Отмена'}</button>
      <button className="primary" disabled={busy || Boolean(result) || !ids.length || (needsTag && !tag.trim())}>
        {busy ? 'Обработка…' : 'Применить'}
      </button>
    </div>
  </form>
}
