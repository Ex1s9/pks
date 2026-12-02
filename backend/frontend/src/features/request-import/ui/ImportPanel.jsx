import './import.css'
import { useState } from 'react'
import { requestApi } from '../../../entities/request'
import { ErrorBox } from '../../../shared/ui'

export function ImportPanel({ reload }) {
  const [file, setFile] = useState(null)
  const [preview, setPreview] = useState(null)
  const [result, setResult] = useState(null)
  const [mode, setMode] = useState('CREATE_ONLY')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function inspect() {
    setBusy(true)
    setError(null)
    try {
      setPreview(await requestApi.preview(file))
      setResult(null)
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  async function apply() {
    setBusy(true)
    setError(null)
    try {
      setResult(await requestApi.import({ token: preview.token, mode }))
      reload()
    } catch (reason) {
      setError(reason)
    } finally {
      setBusy(false)
    }
  }

  const errors = result?.errors || preview?.errors || []
  return (
    <div className="import-panel">
      <label>CSV-файл
        <input type="file" accept=".csv,text/csv" disabled={busy} onChange={event => {
          setFile(event.target.files[0])
          setPreview(null)
          setResult(null)
          setError(null)
        }} />
      </label>
      <button onClick={inspect} disabled={!file || busy}>Проверить файл</button>
      <ErrorBox error={error} />
      {preview && <>
        <div className="summary-line">
          <span className="ok">Корректных: {preview.validCount}</span>
          <span className="bad">Ошибок: {preview.errorCount}</span>
        </div>
        <label>Режим
          <select value={mode} disabled={busy || Boolean(result)} onChange={event => setMode(event.target.value)}>
            <option value="CREATE_ONLY">Только новые</option>
            <option value="UPSERT_BY_CODE">Создать или обновить по коду</option>
          </select>
        </label>
        <button className="primary" disabled={busy || preview.errorCount > 0 || Boolean(result)} onClick={apply}>
          {busy ? 'Обработка…' : 'Применить'}
        </button>
      </>}
      {result && <p className="success">Создано: {result.created}, обновлено: {result.updated}</p>}
      {errors.length > 0 && <div className="row-errors">
        {errors.map((error, index) => <div key={index}>Строка {error.row}: {error.message}</div>)}
      </div>}
    </div>
  )
}
