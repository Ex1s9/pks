import { useCallback, useEffect, useState } from 'react'

export function useResource(loader) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)
  const [version, setVersion] = useState(0)
  const reload = useCallback(() => setVersion(value => value + 1), [])

  useEffect(() => {
    const controller = new AbortController()
    let active = true
    setLoading(true)
    setError(null)

    Promise.resolve().then(() => loader(controller.signal)).then(result => {
      if (active) setData(result)
    }).catch(reason => {
      if (active) setError(reason)
    }).finally(() => {
      if (active) setLoading(false)
    })

    return () => {
      active = false
      controller.abort()
    }
  }, [loader, version])

  return { data, error, loading, reload, setError }
}
