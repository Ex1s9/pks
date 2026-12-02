import { parseRoute } from './route.js'

export function subscribe(callback) {
  window.addEventListener('hashchange', callback)
  window.addEventListener('popstate', callback)
  return () => {
    window.removeEventListener('hashchange', callback)
    window.removeEventListener('popstate', callback)
  }
}

export function snapshot() {
  return window.location.hash.slice(1) || '/requests'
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
