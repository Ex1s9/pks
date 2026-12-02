import './zones.css'
import { useCallback, useState } from 'react'
import { useAuth } from '../../../entities/session'
import { zoneApi, zoneLabels } from '../../../entities/zone'
import { ZoneForm } from '../../../features/zone-form'
import { closeModal, openModal, useRoute } from '../../../shared/lib/navigation'
import { useResource } from '../../../shared/lib/use-resource'
import { EmptyState, ErrorBox, Loading, Modal, PageHeader } from '../../../shared/ui'

export function ZonesPage() {
  const { isAdmin } = useAuth()
  const route = useRoute()
  const loader = useCallback(signal => zoneApi.list(isAdmin, signal), [isAdmin])
  const { data: items, error, loading, reload, setError } = useResource(loader)
  const [busyId, setBusyId] = useState(null)
  const editing = items?.find(item => String(item.id) === route.id)

  async function toggle(item) {
    setBusyId(item.id)
    setError(null)
    try {
      await zoneApi.toggle(item)
      reload()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusyId(null)
    }
  }

  function saved() {
    closeModal()
    reload()
  }

  return <>
    <PageHeader title="Зоны" description="Справочник зон доступа">
      {isAdmin && <button className="primary" onClick={() => openModal('new')}>+ Создать зону</button>}
    </PageHeader>
    <ErrorBox error={error} />
    {loading && !items && <Loading />}
    {items?.length === 0 && <EmptyState>Зоны пока не созданы</EmptyState>}
    <div className="cards zones">
      {items?.map(item => <article className={`card ${!item.enabled ? 'disabled' : ''}`} key={item.id}>
        <div>
          <small>{zoneLabels[item.type]}</small><h2>{item.name}</h2>
          <span className={`zone-state ${item.enabled ? 'enabled' : ''}`}>{item.enabled ? 'Активна' : 'Отключена'}</span>
        </div>
        {isAdmin && <div className="actions">
          <button onClick={() => openModal('edit', item.id)}>Изменить</button>
          <button disabled={busyId === item.id} onClick={() => toggle(item)}>
            {item.enabled ? 'Отключить' : 'Включить'}
          </button>
        </div>}
      </article>)}
    </div>
    {isAdmin && route.modal && <Modal title={route.modal === 'new' ? 'Новая зона' : 'Редактирование зоны'} onClose={closeModal}>
      {loading ? <Loading /> : route.modal === 'new' || editing
        ? <ZoneForm key={editing?.id || 'new'} item={editing} onClose={closeModal} onSaved={saved} />
        : <EmptyState>Зона не найдена</EmptyState>}
    </Modal>}
  </>
}
