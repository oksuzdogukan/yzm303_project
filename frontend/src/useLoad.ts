import { useEffect, useEffectEvent, useState } from 'react'

interface Loaded<T> {
  key: string
  data: T | null
  error: unknown
}

/**
 * Loads data when the component appears and again whenever `key` changes
 * (e.g. key = assessment id + logged-in user).
 * Returns the data, the error, whether it is loading, and setData so an action can show
 * the fresh object the backend returned without loading again.
 */
export function useLoad<T>(load: () => Promise<T>, key: string) {
  const [result, setResult] = useState<Loaded<T>>({ key: '', data: null, error: null })

  // The newest `load` function, without restarting the effect on every render.
  const runLoad = useEffectEvent(load)

  useEffect(() => {
    let cancelled = false // ignore an old answer that arrives after the key changed
    runLoad().then(
      (data) => !cancelled && setResult({ key, data, error: null }),
      (error) => !cancelled && setResult({ key, data: null, error }),
    )
    return () => {
      cancelled = true
    }
  }, [key])

  const setData = (data: T) => setResult({ key, data, error: null })
  const loading = result.key !== key

  return { data: result.data, error: loading ? null : result.error, loading, setData }
}
