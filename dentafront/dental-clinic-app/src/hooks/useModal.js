import { useEffect, useRef } from "react"

/**
 * Opens a <dialog> for as long as its component is mounted. The browser keeps the focus inside; it goes back to
 * where it was afterwards.
 */
export function useModal() {
  const ref = useRef(null)
  useEffect(() => {
    const dialog = ref.current
    const opener = document.activeElement
    dialog.showModal()
    return () => {
      dialog.close()
      // React may have removed the dialog already, and then the browser does not do this itself.
      opener?.focus?.({ preventScroll: true })
    }
  }, [])
  return ref
}
