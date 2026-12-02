export function startResourceLoad(loader, { onSuccess, onError, onSettled }) {
  const controller = new AbortController()
  let active = true

  Promise.resolve().then(() => loader(controller.signal)).then(result => {
    if (active) onSuccess(result)
  }).catch(reason => {
    if (active) onError(reason)
  }).finally(() => {
    if (active) onSettled()
  })

  return () => {
    active = false
    controller.abort()
  }
}
