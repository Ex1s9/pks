import { useCallback } from 'react'
import { requestApi } from '../../../entities/request'
import { RequestForm } from '../../../features/request-form'
import { BulkRequestForm } from '../../../features/request-bulk'
import { ImportPanel } from '../../../features/request-import'
import { RequestDetails } from '../../../widgets/request-details'
import { closeModal } from '../../../shared/lib/navigation'
import { useResource } from '../../../shared/lib/use-resource'
import { ErrorBox, Loading, Modal } from '../../../shared/ui'

function RequestEditor({ id, zones, onSaved }) {
  const loader = useCallback(signal => id ? requestApi.get(id, signal) : Promise.resolve(null), [id])
  const { data, error, loading } = useResource(loader)
  if (loading) return <Loading />
  if (error) return <ErrorBox error={error} />
  return <RequestForm item={data} zones={zones} onClose={closeModal} onSaved={onSaved} />
}

const bulkTitles = {
  ARCHIVE: 'Архивировать заявки', RESTORE: 'Восстановить заявки',
  CHANGE_STATUS: 'Сменить статус', ADD_TAG: 'Добавить тег', REMOVE_TAG: 'Удалить тег',
}

export function RequestDialogs({ route, zones, selected, onSaved, reload, onBulkSaved, canEdit }) {
  if (route.modal === 'details' && route.id) {
    return <Modal title="Карточка заявки" wide onClose={closeModal}>
      <RequestDetails key={route.id} id={route.id} onClose={closeModal} reload={reload} />
    </Modal>
  }
  if (!canEdit) return null
  if (route.modal === 'new' || (route.modal === 'edit' && route.id)) {
    return <Modal title={route.modal === 'new' ? 'Новая заявка' : 'Редактирование заявки'} wide onClose={closeModal}>
      <RequestEditor key={route.id || 'new'} id={route.modal === 'edit' ? route.id : null}
        zones={zones} onSaved={onSaved} />
    </Modal>
  }
  if (route.modal === 'import') {
    return <Modal title="Импорт CSV" onClose={closeModal}><ImportPanel reload={reload} /></Modal>
  }
  if (route.modal === 'bulk' && bulkTitles[route.id]) {
    return <Modal title={bulkTitles[route.id]} onClose={closeModal}>
      <BulkRequestForm operation={route.id} ids={selected} onClose={closeModal} onSaved={onBulkSaved} />
    </Modal>
  }
  return null
}
