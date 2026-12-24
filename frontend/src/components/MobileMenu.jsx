import { useEffect, useRef } from "react"
import { NavLink, useLocation } from "react-router-dom"
import { X } from "lucide-react"
import { CLINIC } from "../content/clinic.js"
import { useModal } from "../hooks/useModal.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { NAV_ROUTES } from "../i18n/routes.js"
import { useAuth } from "../lib/AuthContext.jsx"
import Button from "./Button.jsx"
import styles from "./MobileMenu.module.css"

/** A sheet from the bottom of the screen, within reach of the thumb. */
export default function MobileMenu({ account, onClose }) {
  const { t, to } = useLanguage()
  const { isStaff } = useAuth()
  const { pathname } = useLocation()
  const ref = useModal()
  const openedAt = useRef(pathname)

  // Following any link closes the menu.
  useEffect(() => {
    if (pathname !== openedAt.current) onClose()
  }, [pathname, onClose])

  return (
    <dialog
      ref={ref}
      className={styles.sheet}
      aria-label={t.nav.menu}
      onCancel={(event) => {
        event.preventDefault()
        onClose()
      }}
      onMouseDown={(event) => event.target === ref.current && onClose()}
    >
      <div className={styles.inner}>
        <div className={styles.top}>
          <NavLink to={account.to} className={styles.account}>{account.label}</NavLink>
          <button type="button" className={styles.close} onClick={onClose} aria-label={t.nav.close}>
            <X size={20} strokeWidth={1.75} aria-hidden="true" />
          </button>
        </div>
        <nav className={styles.nav} aria-label={t.nav.main}>
          {NAV_ROUTES.map((route) => (
            <NavLink key={route} to={to(route)} onClick={onClose}>{t.nav[route]}</NavLink>
          ))}
        </nav>
        <div className={styles.actions}>
          {!isStaff && <Button to={to("book")}>{t.actions.book}</Button>}
          <Button variant="soft" href={CLINIC.phoneHref}>{t.actions.callNumber(CLINIC.phone)}</Button>
        </div>
        <p className={styles.hours}>
          <span>{t.common.weekdays}</span> <span className="numbers">{CLINIC.hours.weekdays}</span>
          <span>{t.common.saturday}</span> <span className="numbers">{CLINIC.hours.saturday}</span>
        </p>
      </div>
    </dialog>
  )
}
