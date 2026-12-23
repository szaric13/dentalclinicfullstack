import { useId } from "react"
import { X } from "lucide-react"
import { useModal } from "../hooks/useModal.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import styles from "./Dialog.module.css"

/** Mounted means open. Escape, the button and a click beside it call onClose. */
export default function Dialog({ title, onClose, wide, children }) {
  const { t } = useLanguage()
  const ref = useModal()
  const titleId = useId()

  return (
    <dialog
      ref={ref}
      className={`${styles.dialog} ${wide ? styles.wide : ""}`}
      aria-labelledby={titleId}
      onCancel={(event) => {
        // React passes on the event of a dialog that was opened from this one.
        if (event.target !== ref.current) return
        event.preventDefault()
        onClose()
      }}
      onMouseDown={(event) => event.target === ref.current && onClose()}
    >
      <div className={styles.content}>
        <div className={styles.head}>
          <h2 id={titleId}>{title}</h2>
          <button type="button" onClick={onClose} aria-label={t.actions.close}>
            <X size={20} strokeWidth={1.75} aria-hidden="true" />
          </button>
        </div>
        {children}
      </div>
    </dialog>
  )
}

export function DialogActions({ children }) {
  return <div className={styles.actions}>{children}</div>
}
