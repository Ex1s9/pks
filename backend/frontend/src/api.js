const API_ROOT = '/api'
let accessToken = localStorage.getItem('accessToken')
let refreshToken = localStorage.getItem('refreshToken')
let refreshPromise = null

export class ApiError extends Error {
  constructor(message, status, body) {
    super(message)
    this.status = status
    this.body = body
  }
}

export function getStoredTokens() {
  return { accessToken, refreshToken }
}

export function setTokens(tokens) {
  accessToken = tokens?.accessToken || null
  refreshToken = tokens?.refreshToken || null
  if (accessToken) localStorage.setItem('accessToken', accessToken)
  else localStorage.removeItem('accessToken')
  if (refreshToken) localStorage.setItem('refreshToken', refreshToken)
  else localStorage.removeItem('refreshToken')
}

async function parse(response) {
  if (response.status === 204) return null
  if ((response.headers.get('content-type') || '').includes('json')) return response.json()
  return response.text()
}

async function renew() {
  if (!refreshToken) throw new ApiError('Сессия завершена', 401)
  if (!refreshPromise) {
    refreshPromise = fetch(`${API_ROOT}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken }),
    }).then(async (response) => {
      const body = await parse(response)
      if (!response.ok) throw new ApiError(body?.message || 'Не удалось обновить сессию', response.status, body)
      setTokens(body)
      window.dispatchEvent(new CustomEvent('auth:tokens', { detail: body }))
      return body
    }).catch((error) => {
      setTokens(null)
      window.dispatchEvent(new Event('auth:expired'))
      throw error
    }).finally(() => { refreshPromise = null })
  }
  return refreshPromise
}

export function refreshSession() {
  return renew()
}

export async function api(path, options = {}, retry = true) {
  const headers = new Headers(options.headers || {})
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)
  if (options.body && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json')
    if (typeof options.body !== 'string') options = { ...options, body: JSON.stringify(options.body) }
  }
  const response = await fetch(`${API_ROOT}${path}`, { ...options, headers })
  if (response.status === 401 && retry && refreshToken && path !== '/auth/refresh') {
    await renew()
    return api(path, options, false)
  }
  const body = await parse(response)
  if (!response.ok) {
    const fields = body?.fieldErrors ? Object.values(body.fieldErrors).join(', ') : ''
    throw new ApiError([body?.message || `Ошибка ${response.status}`, fields].filter(Boolean).join(': '), response.status, body)
  }
  return body
}

export async function downloadCsv(query) {
  const headers = accessToken ? { Authorization: `Bearer ${accessToken}` } : {}
  let response = await fetch(`${API_ROOT}/requests/export?${query}`, { headers })
  if (response.status === 401 && refreshToken) {
    await renew()
    response = await fetch(`${API_ROOT}/requests/export?${query}`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    })
  }
  if (!response.ok) throw new ApiError('Не удалось экспортировать CSV', response.status)
  const url = URL.createObjectURL(await response.blob())
  const link = document.createElement('a')
  link.href = url
  link.download = 'requests.csv'
  link.click()
  URL.revokeObjectURL(url)
}

export function queryString(values) {
  const query = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) query.set(key, value)
  })
  return query.toString()
}
