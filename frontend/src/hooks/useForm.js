import { useState } from "react"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { errorText } from "../lib/errors.js"

/**
 * State of one form.
 *
 * @param validate returns an object with a message for every invalid field
 * @param onSubmit receives the values; what it throws is shown above the button, or at the fields the server named
 */
export function useForm({ initial, validate = () => ({}), onSubmit }) {
  const language = useLanguage()
  const [values, setValues] = useState(initial)
  const [errors, setErrors] = useState({})
  const [failure, setFailure] = useState(null)
  const [busy, setBusy] = useState(false)

  const set = (name, value) => {
    setValues((previous) => ({ ...previous, [name]: value }))
    setErrors(({ [name]: _, ...rest }) => rest)
  }

  const showErrors = (form, found) => {
    setErrors(found)
    // Fields are looked up in the order of the page, not of the validation.
    const first = [...form.elements].find((element) => found[element.name])
    first?.focus()
  }

  const submit = async (event) => {
    event.preventDefault()
    if (busy) return
    const form = event.currentTarget
    setFailure(null)
    const found = validate(values)
    if (Object.keys(found).length > 0) {
      showErrors(form, found)
      return
    }
    setErrors({})
    setBusy(true)
    try {
      await onSubmit(values)
    } catch (error) {
      const fields = error.response?.data?.errors
      if (fields && language.lang === "sr" && Object.keys(fields).every((name) => name in initial)) {
        showErrors(form, fields)
      } else {
        setFailure(errorText(error, language))
      }
    } finally {
      setBusy(false)
    }
  }

  /** Connects a field component to the form. */
  const field = (name) => ({
    name,
    value: values[name],
    error: errors[name],
    onChange: (event) => set(name, event.target.type === "checkbox" ? event.target.checked : event.target.value),
  })

  return { values, set, field, errors, failure, setFailure, busy, submit, reset: () => setValues(initial) }
}
