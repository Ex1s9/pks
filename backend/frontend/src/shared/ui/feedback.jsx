export function ErrorBox({ error }) {
  if (!error) return null
  return <div className="error" role="alert">{error.message || String(error)}</div>
}

export function Loading() {
  return <div className="loading" role="status">Загрузка…</div>
}

export function EmptyState({ children = 'Пока нет записей' }) {
  return <div className="empty-state">{children}</div>
}

export function PageHeader({ title, description, children }) {
  return (
    <div className="page-head">
      <div><h1>{title}</h1><p>{description}</p></div>
      {children && <div className="actions">{children}</div>}
    </div>
  )
}
