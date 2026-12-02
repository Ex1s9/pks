import './analytics.css'
import { useCallback } from 'react'
import { analyticsApi } from '../../../entities/analytics'
import { requestLabels } from '../../../entities/request'
import { useResource } from '../../../shared/lib/use-resource'
import { EmptyState, ErrorBox, Loading, PageHeader } from '../../../shared/ui'

export function AnalyticsPage() {
  const loader = useCallback(signal => analyticsApi.summary(signal), [])
  const { data, error, loading } = useResource(loader)
  if (loading) return <Loading />
  if (error) return <ErrorBox error={error} />
  if (!data) return <EmptyState />
  const cards = [
    ['Всего', data.total], ['Активных', data.active], ['Архивных', data.archived],
    ['Срочных', data.urgent], ['Средний срок', `${data.averageAccessDays.toFixed(1)} дн.`],
  ]
  const groups = [['По статусу', data.byStatus], ['По приоритету', data.byPriority], ['По зонам', data.byZone]]

  return <>
    <PageHeader title="Аналитика" description="Сводка по заявкам" />
    <div className="cards">
      {cards.map(([label, value]) => <div className="card" key={label}><small>{label}</small><strong>{value}</strong></div>)}
    </div>
    <div className="group-grid">
      {groups.map(([title, items]) => <section className="panel" key={title}>
        <h2>{title}</h2>
        {Object.entries(items).length === 0 && <EmptyState>Нет данных</EmptyState>}
        {Object.entries(items).map(([label, value]) => <div className="metric" key={label}>
          <span>{requestLabels[label] || label}</span><b>{value}</b>
        </div>)}
      </section>)}
    </div>
  </>
}
