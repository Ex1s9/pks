import { useState } from 'react'
import { ZONE_TYPES, zoneApi, zoneLabels } from '../../../entities/zone'
import { ErrorBox } from '../../../shared/ui'

export function ZoneForm({ item, onSaved, onClose }) {
  const [name, setName] = useState(item?.name || '')
  const [type, setType] = useState(item?.type || 'PUBLIC')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await zoneApi.save(item, { name: name.trim(), type })
      onSaved()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  return <form onSubmit={submit}>
    <div className="form-stack">
      <label>Название зоны
        <input required maxLength={100} value={name} onChange={event => setName(event.target.value)} />
      </label>
      <label>Тип зоны
        <select value={type} onChange={event => setType(event.target.value)}>
          {ZONE_TYPES.map(value => <option key={value} value={value}>{zoneLabels[value]}</option>)}
        </select>
      </label>
    </div>
    <ErrorBox error={error} />
    <div className="actions form-actions">
      <button type="button" onClick={onClose}>Отмена</button>
      <button className="primary" disabled={busy || !name.trim()}>{busy ? 'Сохраняем…' : 'Сохранить'}</button>
    </div>
  </form>
}
