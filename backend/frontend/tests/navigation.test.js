import assert from 'node:assert/strict'
import { afterEach, beforeEach, test } from 'node:test'
import { closeModal, navigate, openModal, snapshot, subscribe } from '../src/shared/lib/history.js'
import { parseRoute } from '../src/shared/lib/route.js'

function createWindow(hash = '') {
  const target = new EventTarget()
  const entries = [{ hash, state: null }]
  let position = 0
  target.location = { get hash() { return entries[position].hash } }
  target.history = {
    get state() { return entries[position].state },
    get length() { return entries.length },
    pushState(state, unused, hash) {
      entries.splice(position + 1)
      entries.push({ state, hash })
      position++
    },
    replaceState(state, unused, hash) {
      entries[position] = { state, hash }
    },
    back() {
      if (position === 0) return
      position--
      target.dispatchEvent(new Event('popstate'))
    },
    forward() {
      if (position === entries.length - 1) return
      position++
      target.dispatchEvent(new Event('popstate'))
    },
  }
  return target
}

const previousWindow = globalThis.window
beforeEach(() => { globalThis.window = createWindow() })
afterEach(() => {
  if (previousWindow === undefined) delete globalThis.window
  else globalThis.window = previousWindow
})

test('returning from zones restores the requests route', () => {
  assert.equal(snapshot(), '/requests')
  navigate('/zones')
  assert.equal(parseRoute(snapshot()).path, '/zones')
  window.history.back()
  assert.equal(parseRoute(snapshot()).path, '/requests')
  window.history.forward()
  assert.equal(parseRoute(snapshot()).path, '/zones')
})

test('Back closes a request dialog and Forward reopens it', () => {
  openModal('details', 'request-1')
  assert.deepEqual(parseRoute(snapshot()), { path: '/requests', modal: 'details', id: 'request-1' })
  window.history.back()
  assert.equal(parseRoute(snapshot()).modal, null)
  assert.equal(parseRoute(snapshot()).path, '/requests')
  window.history.forward()
  assert.equal(parseRoute(snapshot()).id, 'request-1')
  closeModal()
  assert.equal(snapshot(), '/requests')
})

test('a zone dialog opened from a direct link closes without leaving the app', () => {
  globalThis.window = createWindow('#/zones?modal=edit&id=12')
  closeModal()
  assert.equal(snapshot(), '/zones')
  assert.equal(window.history.length, 1)
})

test('replacing one modal with another preserves its return page', () => {
  navigate('/zones')
  openModal('new')
  openModal('edit', 12)
  assert.equal(window.history.length, 3)
  closeModal()
  assert.equal(snapshot(), '/zones')
})

test('navigation subscriptions can be safely cleaned up', () => {
  let notifications = 0
  const unsubscribe = subscribe(() => { notifications++ })
  navigate('/zones')
  assert.equal(notifications, 1)
  unsubscribe()
  navigate('/requests')
  window.history.back()
  assert.equal(notifications, 1)
})

test('navigating to the current page does not create duplicate history entries', () => {
  navigate('/zones')
  const length = window.history.length
  navigate('/zones')
  assert.equal(window.history.length, length)
})
