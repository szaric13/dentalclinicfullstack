import Button from "./Button.jsx"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import styles from "./Notice.module.css"

/** @param kind error (announced at once), warning or info */
export default function Notice({ kind = "info", children }) {
  return (
    <div className={`${styles.notice} ${styles[kind]}`} role={kind === "error" ? "alert" : undefined}>
      {children}
    </div>
  )
}

export function LoadError({ message, onRetry }) {
  const { t } = useLanguage()
  return (
    <Notice kind="error">
      <p>{message}</p>
      <Button variant="soft" size="small" onClick={onRetry}>{t.actions.retry}</Button>
    </Notice>
  )
}

export function Loading({ className = "" }) {
  const { t } = useLanguage()
  return (
    <div className={`${styles.loading} ${className}`} role="status">
      <span className="sr-only">{t.common.loading}</span>
      <i /><i /><i />
    </div>
  )
}
