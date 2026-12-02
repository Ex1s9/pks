import { useSyncExternalStore } from 'react'
import { parseRoute } from './route'
import { snapshot, subscribe } from './history'

export { navigate, openModal, closeModal } from './history'

export function useRoute() {
  return parseRoute(useSyncExternalStore(subscribe, snapshot))
}
