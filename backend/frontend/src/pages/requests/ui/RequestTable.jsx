import { requestLabels } from '../../../entities/request'
import { formatDate } from '../../../shared/lib/format'
import { EmptyState } from '../../../shared/ui'

export function RequestTable({ items, selected, setSelected, canEdit, onDetails, onEdit }) {
  if (!items.length) return <EmptyState>По этим фильтрам заявок не найдено</EmptyState>
  const allSelected = items.every(item => selected.includes(item.id))
  return <div className="table-wrap">
    <table>
      <thead><tr>
        {canEdit && <th><input type="checkbox" aria-label="Выбрать все заявки" checked={allSelected}
          onChange={event => setSelected(event.target.checked ? items.map(item => item.id) : [])} /></th>}
        <th>Код</th><th>Статус</th><th>Получатель</th><th>Зоны</th><th>Срок</th>
        <th>Приоритет</th><th>Создана</th>{canEdit && <th>Действия</th>}
      </tr></thead>
      <tbody>{items.map(item => <tr key={item.id} className={item.urgent ? 'urgent' : ''}>
        {canEdit && <td><input type="checkbox" aria-label={`Выбрать ${item.code}`} checked={selected.includes(item.id)}
          onChange={event => setSelected(event.target.checked
            ? [...selected, item.id] : selected.filter(id => id !== item.id))} /></td>}
        <td><button className="link" onClick={() => onDetails(item.id)}>{item.code}</button></td>
        <td><span className={`badge ${item.status}`}>{requestLabels[item.status]}</span></td>
        <td>{item.recipient.displayName}</td>
        <td>{item.zones.map(zone => zone.name).join(', ')}</td>
        <td>{item.accessDays}</td><td>{item.urgent && '⚡ '}{requestLabels[item.priority]}</td>
        <td>{formatDate(item.createdAt)}</td>
        {canEdit && <td><button onClick={() => onEdit(item.id)}>Изменить</button></td>}
      </tr>)}</tbody>
    </table>
  </div>
}
