import { useCallback, useEffect, useRef, useState } from "react"

/**
 * Loads data when the component appears and whenever a value in `deps` changes. An answer that arrives after a
 * newer request is ignored. While loading, and when a reload fails, the previous data stays available.
 */
export function useLoad(load, deps = []) {
  const [state, setState] = useState({ data: null, error: null, loading: true })
  const latest = useRef(0)

  // The caller lists what the function depends on, as with useEffect.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  const run = useCallback(load, deps)

  const request = useCallback(
    async (isReload) => {
      const id = ++latest.current
      setState((previous) => ({ ...previous, error: null, loading: true }))
      try {
        const data = await run()
        if (id === latest.current) setState({ data, error: null, loading: false })
      } catch (error) {
        if (id !== latest.current) return
        setState((previous) => ({ data: isReload ? previous.data : null, error, loading: false }))
      }
    },
    [run]
  )
  const reload = useCallback(() => request(true), [request])

  useEffect(() => {
    request(false)
    return () => {
      // Whatever is still on its way belongs to the previous values; the counter is meant to be the newest one.
      // eslint-disable-next-line react-hooks/exhaustive-deps
      latest.current++
    }
  }, [request])

  return { ...state, reload }
}
