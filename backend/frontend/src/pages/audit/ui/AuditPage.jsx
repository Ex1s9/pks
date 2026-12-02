import './audit.css'
import { useCallback, useState } from 'react'
import { auditApi } from '../../../entities/audit'
import { formatDate } from '../../../shared/lib/format'
import { useDebouncedValue } from '../../../shared/lib/use-debounced-value'
import { useResource } from '../../../shared/lib/use-resource'
import { EmptyState, ErrorBox, Loading, PageHeader, Pager } from '../../../shared/ui'

export function AuditPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const debouncedSearch = useDebouncedValue(search)
  const loader = useCallback(signal => auditApi.list({
    search: debouncedSearch, page, size: 20, sort: 'occurredAt,desc',
  }, signal), [debouncedSearch, page])
  const { data, error, loading } = useResource(loader)

  return <>
    <PageHeader title="Аудит" description="Журнал действий системы" />
    <div className="panel">
      <label className="search-wide">Поиск по журналу
        <input placeholder="Пользователь, событие или описание" value={search} onChange={event => {
          setSearch(event.target.value)
          setPage(0)
        }} />
      </label>
    </div>
    <ErrorBox error={error} />
    {loading && !data && <Loading />}
    {data?.content.length === 0 && <EmptyState>События не найдены</EmptyState>}
    {data?.content.length > 0 && <div className="table-wrap">
      <table><thead><tr>
        <th>Время</th><th>Пользователь</th><th>Событие</th><th>Объект</th><th>Описание</th><th>Correlation ID</th>
      </tr></thead><tbody>
        {data.content.map(item => <tr key={item.id}>
          <td>{formatDate(item.occurredAt)}</td><td>{item.accountEmail || '—'}</td>
          <td>{item.eventType}</td><td>{item.entityType || '—'} {item.entityId || ''}</td>
          <td>{item.description}</td><td><code>{item.correlationId || '—'}</code></td>
        </tr>)}
      </tbody></table>
    </div>}
    <Pager page={data} setPage={setPage} />
  </>
}
