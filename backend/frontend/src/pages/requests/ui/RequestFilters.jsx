import { REQUEST_PRIORITIES, REQUEST_STATUSES, requestLabels } from '../../../entities/request'

export function RequestFilters({ filters, zones, onChange }) {
  return (
    <section className="panel filters" aria-label="Фильтры заявок">
      <label>Поиск<input placeholder="Код, имя, обоснование" value={filters.search}
        onChange={event => onChange({ search: event.target.value })} /></label>
      <label>Статус<select value={filters.status} onChange={event => onChange({ status: event.target.value })}>
        <option value="">Все статусы</option>
        {REQUEST_STATUSES.map(value => <option key={value} value={value}>{requestLabels[value]}</option>)}
      </select></label>
      <label>Приоритет<select value={filters.priority} onChange={event => onChange({ priority: event.target.value })}>
        <option value="">Любой приоритет</option>
        {REQUEST_PRIORITIES.map(value => <option key={value} value={value}>{requestLabels[value]}</option>)}
      </select></label>
      <label>Зона<select value={filters.zoneId} onChange={event => onChange({ zoneId: event.target.value })}>
        <option value="">Все зоны</option>
        {zones.map(zone => <option key={zone.id} value={zone.id}>{zone.name}</option>)}
      </select></label>
      <label>Тег<input placeholder="Название тега" value={filters.tag}
        onChange={event => onChange({ tag: event.target.value })} /></label>
      <label>Срочность<select value={filters.urgent} onChange={event => onChange({ urgent: event.target.value })}>
        <option value="">Любая</option><option value="true">Срочные</option><option value="false">Несрочные</option>
      </select></label>
      <label>Дней от<input type="number" min={1} value={filters.accessDaysMin}
        onChange={event => onChange({ accessDaysMin: event.target.value })} /></label>
      <label>Дней до<input type="number" min={1} value={filters.accessDaysMax}
        onChange={event => onChange({ accessDaysMax: event.target.value })} /></label>
      <label>Условие срока<select value={filters.accessDaysOp} onChange={event => onChange({ accessDaysOp: event.target.value })}>
        <option value="">Без условия</option><option value="eq">Равно</option><option value="gt">Больше</option>
        <option value="gte">Не меньше</option><option value="lt">Меньше</option><option value="lte">Не больше</option>
      </select></label>
      <label>Значение дней<input type="number" min={1} value={filters.accessDaysValue}
        onChange={event => onChange({ accessDaysValue: event.target.value })} /></label>
      <label>Сортировка<select value={filters.sort} onChange={event => onChange({ sort: event.target.value })}>
        <option value="createdAt,desc">Сначала новые</option><option value="createdAt,asc">Сначала старые</option>
        <option value="accessDays,desc">Срок: убывание</option><option value="priority,desc">Приоритет</option>
      </select></label>
      <label className="check"><input type="checkbox" checked={filters.archived}
        onChange={event => onChange({ archived: event.target.checked })} />Архив</label>
    </section>
  )
}
