import { useCallback, useEffect, useState } from 'react'
import { startResourceLoad } from './resource'

export function useResource(loader) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)
  const [version, setVersion] = useState(0)
  const reload = useCallback(() => setVersion(value => value + 1), [])

  useEffect(() => {
    setLoading(true)
    setError(null)
    return startResourceLoad(loader, {
      onSuccess: setData,
      onError: setError,
      onSettled: () => setLoading(false),
    })
  }, [loader, version])

  return { data, error, loading, reload, setError }
}
