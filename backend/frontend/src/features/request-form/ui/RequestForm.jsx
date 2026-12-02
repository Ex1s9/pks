import { useState } from 'react'
import { REQUEST_STATUSES, requestApi, requestLabels } from '../../../entities/request'
import { ErrorBox } from '../../../shared/ui'
import { createRequestForm, toRequestBody } from '../model/request-form'

export function RequestForm({ item, zones, onClose, onSaved }) {
  const [form, setForm] = useState(() => createRequestForm(item))
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const patch = values => setForm(current => ({ ...current, ...values }))

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await requestApi.save(item, toRequestBody(form))
      onSaved()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  function toggleZone(id) {
    patch({ zoneIds: form.zoneIds.includes(id)
      ? form.zoneIds.filter(value => value !== id) : [...form.zoneIds, id] })
  }

  return (
    <form onSubmit={submit}>
      <div className="form-grid">
        <label className="span-2">Обоснование
          <textarea required maxLength={2000} rows={4} value={form.justification}
            onChange={event => patch({ justification: event.target.value })} />
        </label>
        <label>Статус
          <select value={form.status} onChange={event => patch({ status: event.target.value })}>
            {REQUEST_STATUSES.map(status => <option key={status} value={status}>{requestLabels[status]}</option>)}
          </select>
        </label>
        <label>Срок доступа, дней
          <input type="number" min={1} max={3650} required value={form.accessDays}
            onChange={event => patch({ accessDays: event.target.value })} />
        </label>
        <label>ID заявителя
          <input type="number" min={1} required value={form.requesterId}
            onChange={event => patch({ requesterId: event.target.value })} />
        </label>
        <label>ID получателя
          <input type="number" min={1} required value={form.recipientId}
            onChange={event => patch({ recipientId: event.target.value })} />
        </label>
        <label>ID согласующего (необязательно)
          <input type="number" min={1} value={form.approverId}
            onChange={event => patch({ approverId: event.target.value })} />
        </label>
        <label>Теги через запятую
          <input value={form.tags} onChange={event => patch({ tags: event.target.value })} />
        </label>
        <label className="check">
          <input type="checkbox" checked={form.urgent} onChange={event => patch({ urgent: event.target.checked })} />
          Срочная заявка
        </label>
        <fieldset className="span-2">
          <legend>Зоны доступа</legend>
          <div className="checks">
            {zones.filter(zone => zone.enabled || form.zoneIds.includes(zone.id)).map(zone => (
              <label className="check" key={zone.id}>
                <input type="checkbox" checked={form.zoneIds.includes(zone.id)} onChange={() => toggleZone(zone.id)} />
                {zone.name}{!zone.enabled && ' (отключена)'}
              </label>
            ))}
          </div>
        </fieldset>
      </div>
      <ErrorBox error={error} />
      <div className="actions form-actions">
        <button type="button" onClick={onClose}>Отмена</button>
        <button className="primary" disabled={busy || !form.zoneIds.length}>{busy ? 'Сохраняем…' : 'Сохранить'}</button>
      </div>
    </form>
  )
}
