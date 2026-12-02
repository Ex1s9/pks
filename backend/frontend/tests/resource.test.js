import assert from 'node:assert/strict'
import { setImmediate } from 'node:timers/promises'
import { test } from 'node:test'
import { startResourceLoad } from '../src/shared/lib/resource.js'

function deferred() {
  let resolve
  let reject
  const promise = new Promise((success, failure) => { resolve = success; reject = failure })
  return { promise, resolve, reject }
}

function handlers() {
  const events = []
  return {
    events,
    onSuccess: data => events.push(['success', data]),
    onError: error => events.push(['error', error]),
    onSettled: () => events.push(['settled']),
  }
}

test('async loading returns a callable cleanup rather than a Promise', async () => {
  const result = deferred()
  const callbacks = handlers()
  let signal
  const cleanup = startResourceLoad(value => { signal = value; return result.promise }, callbacks)
  assert.equal(typeof cleanup, 'function')
  await setImmediate()
  cleanup()
  assert.equal(signal.aborted, true)
  result.resolve(['zone'])
  await setImmediate()
  assert.deepEqual(callbacks.events, [])
})

test('an active resource receives its result and finishes loading', async () => {
  const callbacks = handlers()
  const cleanup = startResourceLoad(() => Promise.resolve(['request']), callbacks)
  await setImmediate()
  assert.deepEqual(callbacks.events, [['success', ['request']], ['settled']])
  cleanup()
})

test('loading errors are displayed and finish loading', async () => {
  const callbacks = handlers()
  const error = new Error('Server unavailable')
  const cleanup = startResourceLoad(() => Promise.reject(error), callbacks)
  await setImmediate()
  assert.deepEqual(callbacks.events, [['error', error], ['settled']])
  cleanup()
})

test('late responses cannot overwrite the data after switching pages or filters', async () => {
  const old = deferred()
  const current = deferred()
  const callbacks = handlers()
  const cleanupOld = startResourceLoad(() => old.promise, callbacks)
  await setImmediate()
  cleanupOld()
  const cleanupCurrent = startResourceLoad(() => current.promise, callbacks)
  current.resolve('current page')
  await setImmediate()
  old.resolve('old page')
  await setImmediate()
  assert.deepEqual(callbacks.events, [['success', 'current page'], ['settled']])
  cleanupCurrent()
})

test('a request rejected after closing a modal cannot update its state', async () => {
  const result = deferred()
  const callbacks = handlers()
  const cleanup = startResourceLoad(() => result.promise, callbacks)
  await setImmediate()
  cleanup()
  result.reject(new Error('Aborted'))
  await setImmediate()
  assert.deepEqual(callbacks.events, [])
})
