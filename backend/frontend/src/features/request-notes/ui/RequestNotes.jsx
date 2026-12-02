import './notes.css'
import { useCallback, useState } from 'react'
import { requestApi } from '../../../entities/request'
import { useResource } from '../../../shared/lib/use-resource'
import { formatDate } from '../../../shared/lib/format'
import { EmptyState, ErrorBox, Loading } from '../../../shared/ui'

export function RequestNotes({ requestId, canEdit }) {
  const loader = useCallback(signal => requestApi.notes(requestId, signal), [requestId])
  const { data: notes, error, loading, reload, setError } = useResource(loader)
  const [draft, setDraft] = useState('')
  const [editing, setEditing] = useState(null)
  const [content, setContent] = useState('')
  const [busy, setBusy] = useState(false)

  async function save(note, text, pinned) {
    setBusy(true)
    setError(null)
    try {
      await requestApi.saveNote(requestId, note, { content: text, pinned })
      setDraft('')
      setEditing(null)
      reload()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  async function remove(id) {
    if (!window.confirm('Удалить заметку?')) return
    setBusy(true)
    try {
      await requestApi.deleteNote(requestId, id)
      reload()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="request-notes">
      <h3>Заметки</h3>
      <ErrorBox error={error} />
      {canEdit && <form className="note-add" onSubmit={event => {
        event.preventDefault()
        save(null, draft, false)
      }}>
        <textarea aria-label="Новая заметка" placeholder="Новая заметка" maxLength={2000}
          value={draft} onChange={event => setDraft(event.target.value)} />
        <button disabled={!draft.trim() || busy}>Добавить</button>
      </form>}
      {loading && !notes && <Loading />}
      {notes?.length === 0 && <EmptyState>Заметок пока нет</EmptyState>}
      <div className="notes">
        {notes?.map(note => <article className={`note ${note.pinned ? 'pinned' : ''}`} key={note.id}>
          <div><strong>{note.pinned ? '📌 ' : ''}{note.author}</strong><small>{formatDate(note.updatedAt)}</small></div>
          {editing === note.id ? <form onSubmit={event => {
            event.preventDefault()
            save(note, content, note.pinned)
          }}>
            <textarea aria-label="Текст заметки" maxLength={2000} value={content}
              onChange={event => setContent(event.target.value)} />
            <div className="actions form-actions">
              <button type="button" onClick={() => setEditing(null)}>Отмена</button>
              <button disabled={busy || !content.trim()}>Сохранить</button>
            </div>
          </form> : <p>{note.content}</p>}
          {canEdit && editing !== note.id && <div className="inline-actions">
            <button disabled={busy} onClick={() => save(note, note.content, !note.pinned)}>
              {note.pinned ? 'Открепить' : 'Закрепить'}
            </button>
            <button disabled={busy} onClick={() => { setEditing(note.id); setContent(note.content) }}>Изменить</button>
            <button disabled={busy} className="danger-link" onClick={() => remove(note.id)}>Удалить</button>
          </div>}
        </article>)}
      </div>
    </section>
  )
}
