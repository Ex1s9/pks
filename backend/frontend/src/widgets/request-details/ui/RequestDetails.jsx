import './details.css'
import { useCallback, useState } from 'react'
import { requestApi, requestLabels } from '../../../entities/request'
import { useAuth } from '../../../entities/session'
import { RequestNotes } from '../../../features/request-notes'
import { useResource } from '../../../shared/lib/use-resource'
import { EmptyState, ErrorBox, Loading } from '../../../shared/ui'

export function RequestDetails({ id, onClose, reload }) {
  const { canEdit, isAdmin } = useAuth()
  const loader = useCallback(signal => requestApi.get(id, signal), [id])
  const { data: item, error, loading, setError } = useResource(loader)
  const [busy, setBusy] = useState(false)

  async function action(path, method = 'POST') {
    setBusy(true)
    setError(null)
    try {
      await requestApi.action(id, path, method)
      reload()
      onClose()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <Loading />
  if (!item) return error ? <ErrorBox error={error} /> : <EmptyState>Заявка не найдена</EmptyState>
  const fields = [
    ['Код', item.code], ['Статус', requestLabels[item.status]],
    ['Приоритет', requestLabels[item.priority]], ['Срок', `${item.accessDays} дн.`],
    ['Заявитель', `${item.requester.displayName} (ID ${item.requester.id})`],
    ['Получатель', `${item.recipient.displayName} (ID ${item.recipient.id})`],
    ['Согласующий', item.approver?.displayName || '—'], ['Версия', item.version],
  ]

  return <>
    <ErrorBox error={error} />
    <div className="details">
      {fields.map(([label, value]) => <div key={label}><small>{label}</small><strong>{value}</strong></div>)}
    </div>
    <p className="request-justification"><b>Обоснование:</b> {item.justification}</p>
    <p><b>Зоны:</b> {item.zones.map(zone => zone.name).join(', ')}</p>
    <p><b>Теги:</b> {item.tags.join(', ') || '—'}</p>
    {canEdit && <div className="actions">
      {item.archived
        ? <button disabled={busy} onClick={() => action('/restore')}>Восстановить</button>
        : <button disabled={busy} onClick={() => action('', 'DELETE')}>Архивировать</button>}
      {isAdmin && item.archived && <button className="danger" disabled={busy} onClick={() => {
        if (window.confirm('Удалить безвозвратно?')) action('/permanent', 'DELETE')
      }}>Удалить навсегда</button>}
    </div>}
    <RequestNotes requestId={id} canEdit={canEdit} />
  </>
}
