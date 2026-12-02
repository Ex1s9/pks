import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createRequestForm, toRequestBody } from '../src/features/request-form/model/request-form.js'
import { createUserForm, toUserBody } from '../src/features/user-form/model/user-form.js'
import { defaultFilters, toRequestQuery } from '../src/pages/requests/model/filters.js'

test('an edited request preserves its version and converts form values to API types', () => {
  const form = createRequestForm({
    justification: 'Research', status: 'APPROVED', accessDays: 10, version: 3,
    requester: { id: 1 }, recipient: { id: 2 }, zones: [{ id: 5 }], tags: ['science'],
  })
  const body = toRequestBody({ ...form, accessDays: '20', approverId: '', tags: 'first, , second,' })
  assert.equal(body.version, 3)
  assert.equal(body.status, 'APPROVED')
  assert.equal(body.accessDays, 20)
  assert.equal(body.requesterId, 1)
  assert.equal(body.recipientId, 2)
  assert.equal(body.approverId, null)
  assert.deepEqual(body.zoneIds, [5])
  assert.deepEqual(body.tags, ['first', 'second'])
})

test('new-user forms allow a generated temporary password', () => {
  const form = createUserForm()
  const body = toUserBody({ ...form, firstName: ' Ivan ', lastName: ' Petrov ',
    email: ' ivan@example.org ', organizationalRoleName: ' Employee ' }, false)
  assert.equal(body.temporaryPassword, null)
  assert.equal(body.organizationalRoleName, 'Employee')
  assert.equal(body.email, 'ivan@example.org')
  assert.deepEqual(body.roles, ['VIEWER'])
})

test('updating a user preserves disabled status and excludes create-only fields', () => {
  const form = createUserForm({ firstName: 'Ivan', lastName: 'Petrov', email: 'ivan@example.org',
    enabled: false, roles: ['OPERATOR'] })
  const body = toUserBody(form, true)
  assert.equal(body.enabled, false)
  assert.equal(Object.hasOwn(body, 'temporaryPassword'), false)
  assert.equal(Object.hasOwn(body, 'organizationalRoleName'), false)
})

test('partial access-days filters never send an invalid operator/value pair', () => {
  const partial = { ...defaultFilters, accessDaysOp: 'gte' }
  const query = toRequestQuery(partial)
  assert.equal(query.accessDaysOp, '')
  assert.equal(query.accessDaysValue, '')
  assert.equal(partial.accessDaysOp, 'gte')
  assert.equal(toRequestQuery({ ...partial, accessDaysValue: '10' }).accessDaysValue, '10')
})
