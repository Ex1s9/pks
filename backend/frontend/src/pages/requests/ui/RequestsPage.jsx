import './requests.css'
import { useCallback, useState } from 'react'
import { requestApi } from '../../../entities/request'
import { useAuth } from '../../../entities/session'
import { zoneApi } from '../../../entities/zone'
import { closeModal, openModal, useRoute } from '../../../shared/lib/navigation'
import { useResource } from '../../../shared/lib/use-resource'
import { ErrorBox, Loading, PageHeader, Pager } from '../../../shared/ui'
import { defaultFilters, toRequestQuery } from '../model/filters'
import { RequestDialogs } from './RequestDialogs'
import { RequestFilters } from './RequestFilters'
import { RequestTable } from './RequestTable'

export function RequestsPage() {
  const { canEdit, isAdmin } = useAuth()
  const route = useRoute()
  const [filters, setFilters] = useState(defaultFilters)
  const [selected, setSelected] = useState([])
  const [exporting, setExporting] = useState(false)
  const loader = useCallback(signal => requestApi.list(toRequestQuery(filters), signal), [filters])
  const zoneLoader = useCallback(signal => zoneApi.list(isAdmin, signal), [isAdmin])
  const { data, error, loading, reload, setError } = useResource(loader)
  const zoneResource = useResource(zoneLoader)
  const zones = zoneResource.data || []

  function patch(values) {
    setFilters(current => ({ ...current, ...values, page: values.page ?? 0 }))
    setSelected([])
  }

  function saved() {
    closeModal()
    reload()
  }

  function bulkSaved(result) {
    setSelected([])
    reload()
    if (!result.errors.length) closeModal()
  }

  async function exportCsv() {
    setExporting(true)
    setError(null)
    try {
      await requestApi.export(toRequestQuery(filters))
    } catch (reason) {
      setError(reason)
    } finally {
      setExporting(false)
    }
  }

  return <>
    <PageHeader title="Заявки" description="Управление доступом сотрудников">
      <button disabled={exporting} onClick={exportCsv}>{exporting ? 'Экспорт…' : 'Экспорт CSV'}</button>
      {canEdit && <>
        <button onClick={() => openModal('import')}>Импорт</button>
        <button className="primary" onClick={() => openModal('new')}>+ Новая заявка</button>
      </>}
    </PageHeader>
    <RequestFilters filters={filters} zones={zones} onChange={patch} />
    <ErrorBox error={error || zoneResource.error} />
    {selected.length > 0 && canEdit && <div className="bulk">
      <b>Выбрано: {selected.length}</b>
      <button onClick={() => openModal('bulk', filters.archived ? 'RESTORE' : 'ARCHIVE')}>
        {filters.archived ? 'Восстановить' : 'В архив'}
      </button>
      <button onClick={() => openModal('bulk', 'CHANGE_STATUS')}>Сменить статус</button>
      <button onClick={() => openModal('bulk', 'ADD_TAG')}>Добавить тег</button>
      <button onClick={() => openModal('bulk', 'REMOVE_TAG')}>Удалить тег</button>
    </div>}
    {loading && !data && <Loading />}
    {data && <RequestTable items={data.content} selected={selected} setSelected={setSelected}
      canEdit={canEdit} onDetails={id => openModal('details', id)} onEdit={id => openModal('edit', id)} />}
    <Pager page={data} setPage={page => patch({ page })} />
    <RequestDialogs route={route} zones={zones} selected={selected} canEdit={canEdit}
      reload={reload} onSaved={saved} onBulkSaved={bulkSaved} />
  </>
}
