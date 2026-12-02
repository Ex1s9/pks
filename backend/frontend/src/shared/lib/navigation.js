import { useSyncExternalStore } from 'react'

function subscribe(callback) {
  window.addEventListener('hashchange', callback)
  window.addEventListener('popstate', callback)
  return () => {
    window.removeEventListener('hashchange', callback)
    window.removeEventListener('popstate', callback)
  }
}

function snapshot() {
  return window.location.hash.slice(1) || '/requests'
}

export function parseRoute(value) {
  const separator = value.indexOf('?')
  const path = separator < 0 ? value : value.slice(0, separator)
  const search = separator < 0 ? '' : value.slice(separator + 1)
  const params = new URLSearchParams(search)
  return { path, modal: params.get('modal'), id: params.get('id') }
}

export function useRoute() {
  return parseRoute(useSyncExternalStore(subscribe, snapshot))
}

export function navigate(path, { replace = false, state = null } = {}) {
  if (path === snapshot() && !replace) return
  const method = replace ? 'replaceState' : 'pushState'
  window.history[method](state, '', `#${path}`)
  window.dispatchEvent(new Event('hashchange'))
}

export function openModal(name, id) {
  const current = snapshot()
  const route = parseRoute(current)
  const params = new URLSearchParams({ modal: name })
  if (id) params.set('id', id)
  navigate(`${route.path}?${params}`, {
    replace: Boolean(route.modal),
    state: { modalFrom: window.history.state?.modalFrom || current },
  })
}

export function closeModal() {
  const route = parseRoute(snapshot())
  if (!route.modal) return
  if (window.history.state?.modalFrom === route.path) {
    window.history.back()
  } else {
    navigate(route.path, { replace: true })
  }
}
