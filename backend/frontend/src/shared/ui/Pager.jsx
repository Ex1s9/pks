export function Pager({ page, setPage }) {
  if (!page) return null
  return (
    <nav className="pager" aria-label="Страницы таблицы">
      <button disabled={page.first} onClick={() => setPage(page.number - 1)}>← Назад</button>
      <span>Страница {page.number + 1} из {Math.max(page.totalPages, 1)} · {page.totalElements} записей</span>
      <button disabled={page.last} onClick={() => setPage(page.number + 1)}>Далее →</button>
    </nav>
  )
}
