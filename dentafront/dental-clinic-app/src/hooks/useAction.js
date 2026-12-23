import { useState } from "react"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { errorText } from "../lib/errors.js"

/** Runs one request at a time, for buttons outside of forms, and keeps the message if it fails. */
export function useAction() {
  const language = useLanguage()
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState(null)
  const run = async (action, onError) => {
    setBusy(true)
    setFailure(null)
    try {
      await action()
    } catch (error) {
      setFailure(errorText(error, language))
      onError?.(error)
    } finally {
      setBusy(false)
    }
  }
  return { busy, failure, setFailure, run }
}
