export function parseRoute(value) {
  const separator = value.indexOf('?')
  const path = separator < 0 ? value : value.slice(0, separator)
  const search = separator < 0 ? '' : value.slice(separator + 1)
  const params = new URLSearchParams(search)
  return { path, modal: params.get('modal'), id: params.get('id') }
}

