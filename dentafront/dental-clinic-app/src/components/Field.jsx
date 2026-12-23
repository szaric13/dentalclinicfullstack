import { useId, useState } from "react"
import { Eye, EyeOff } from "lucide-react"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import styles from "./Field.module.css"

/** Label, hint and error of one control, connected to it for screen readers. */
function Field({ label, hint, error, optional, extra, children }) {
  const { t } = useLanguage()
  const id = useId()
  const describedBy = [error && `${id}-error`, hint && `${id}-hint`].filter(Boolean).join(" ") || undefined
  return (
    <div className={`${styles.field} ${error ? styles.invalid : ""}`}>
      <label htmlFor={id}>
        {label} {optional && <span className={styles.optional}>({t.common.optional})</span>}
      </label>
      {children({ id, "aria-invalid": error ? true : undefined, "aria-describedby": describedBy })}
      {error && <p id={`${id}-error`} className={styles.error}>{error}</p>}
      {(hint || extra) && (
        <div className={styles.under}>
          {hint && <p id={`${id}-hint`} className={styles.hint}>{hint}</p>}
          {extra}
        </div>
      )}
    </div>
  )
}

export function TextField({ label, hint, error, optional, type = "text", ...input }) {
  return (
    <Field {...{ label, hint, error, optional }}>
      {(control) => <input type={type} {...control} {...input} />}
    </Field>
  )
}

export function TextArea({ label, hint, error, optional, maxLength, ...input }) {
  return (
    <Field
      {...{ label, hint, error, optional }}
      extra={maxLength && <span className={styles.count}>{input.value.length} / {maxLength}</span>}
    >
      {(control) => <textarea rows={4} maxLength={maxLength} {...control} {...input} />}
    </Field>
  )
}

export function SelectField({ label, hint, error, optional, children, ...input }) {
  return (
    <Field {...{ label, hint, error, optional }}>
      {(control) => <select {...control} {...input}>{children}</select>}
    </Field>
  )
}

export function PasswordField({ label, hint, error, ...input }) {
  const { t } = useLanguage()
  const [visible, setVisible] = useState(false)
  const Icon = visible ? EyeOff : Eye
  return (
    <Field {...{ label, hint, error }}>
      {(control) => (
        <div className={styles.password}>
          <input type={visible ? "text" : "password"} {...control} {...input} />
          <button
            type="button"
            onClick={() => setVisible(!visible)}
            aria-label={visible ? t.actions.hidePassword : t.actions.showPassword}
          >
            <Icon size={20} strokeWidth={1.75} aria-hidden="true" />
          </button>
        </div>
      )}
    </Field>
  )
}

export function Checkbox({ children, error, value, ...input }) {
  const id = useId()
  return (
    <div className={`${styles.checkbox} ${error ? styles.invalid : ""}`}>
      <input
        id={id}
        type="checkbox"
        checked={value}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        {...input}
      />
      <label htmlFor={id}>{children}</label>
      {error && <p id={`${id}-error`} className={styles.error}>{error}</p>}
    </div>
  )
}
