import './users.css'
import { useCallback, useState } from 'react'
import { roleLabels, userApi } from '../../../entities/user'
import { UserForm } from '../../../features/user-form'
import { closeModal, openModal, useRoute } from '../../../shared/lib/navigation'
import { useResource } from '../../../shared/lib/use-resource'
import { EmptyState, ErrorBox, Loading, Modal, PageHeader, Pager } from '../../../shared/ui'
import { TemporaryPassword } from './TemporaryPassword'

export function UsersPage() {
  const route = useRoute()
  const [number, setNumber] = useState(0)
  const [temporary, setTemporary] = useState(null)
  const [busyId, setBusyId] = useState(null)
  const loader = useCallback(signal => userApi.list(number, signal), [number])
  const { data: page, error, loading, reload, setError } = useResource(loader)
  const editing = page?.content.find(item => item.id === route.id)

  function saved(password) {
    if (password) setTemporary(password)
    closeModal()
    reload()
  }

  async function reset(item) {
    if (!window.confirm(`Сбросить пароль ${item.email}?`)) return
    setBusyId(item.id)
    setError(null)
    try {
      const result = await userApi.resetPassword(item.id)
      setTemporary(result.temporaryPassword)
      reload()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusyId(null)
    }
  }

  return <>
    <PageHeader title="Пользователи" description="Учётные записи и роли">
      <button className="primary" onClick={() => openModal('new')}>+ Создать</button>
    </PageHeader>
    <ErrorBox error={error} />
    {temporary && <TemporaryPassword key={temporary} password={temporary} onClose={() => setTemporary(null)} />}
    {loading && !page && <Loading />}
    {page?.content.length === 0 && <EmptyState>Пользователей пока нет</EmptyState>}
    {page?.content.length > 0 && <div className="table-wrap">
      <table><thead><tr><th>Имя</th><th>Email</th><th>Роли</th><th>Статус</th><th>Действия</th></tr></thead>
        <tbody>{page.content.map(item => <tr key={item.id}>
          <td>{item.lastName} {item.firstName} {item.middleName}</td><td>{item.email}</td>
          <td>{item.roles.map(role => roleLabels[role]).join(', ')}</td>
          <td>{item.enabled ? 'Активен' : 'Отключён'}{item.passwordChangeRequired && ' · смена пароля'}</td>
          <td><div className="inline-actions">
            <button onClick={() => openModal('edit', item.id)}>Изменить</button>
            <button disabled={busyId === item.id} onClick={() => reset(item)}>Сбросить пароль</button>
          </div></td>
        </tr>)}</tbody>
      </table>
    </div>}
    <Pager page={page} setPage={setNumber} />
    {route.modal && <Modal title={route.modal === 'new' ? 'Новый пользователь' : 'Редактирование пользователя'} onClose={closeModal}>
      {loading ? <Loading /> : route.modal === 'new' || editing
        ? <UserForm key={editing?.id || 'new'} item={editing} onClose={closeModal} onSaved={saved} />
        : <EmptyState>Пользователь не найден на этой странице списка</EmptyState>}
    </Modal>}
  </>
}
