import { useCallback, useEffect, useState } from "react"
import { Link, NavLink } from "react-router-dom"
import logo from "../assets/logo.svg"
import { CLINIC } from "../content/clinic.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { NAV_ROUTES } from "../i18n/routes.js"
import { useAuth } from "../lib/AuthContext.jsx"
import Button from "./Button.jsx"
import LanguageSwitch from "./LanguageSwitch.jsx"
import MobileMenu from "./MobileMenu.jsx"
import styles from "./Header.module.css"

/** The way into the account: signing in, the patient's appointments or the panel of the practice. */
function useAccountLink() {
  const { t, to } = useLanguage()
  const { isPatient, isStaff } = useAuth()
  if (isStaff) return { to: "/doctor/dashboard", label: t.nav.panel }
  if (isPatient) return { to: to("appointments"), label: t.nav.appointments }
  return { to: to("login"), label: t.nav.login }
}

export default function Header() {
  const { t, to } = useLanguage()
  const { isStaff } = useAuth()
  const account = useAccountLink()
  const [scrolled, setScrolled] = useState(false)
  const [menuOpen, setMenuOpen] = useState(false)
  const closeMenu = useCallback(() => setMenuOpen(false), [])

  useEffect(() => {
    const update = () => setScrolled(window.scrollY > 24)
    update()
    window.addEventListener("scroll", update, { passive: true })
    return () => window.removeEventListener("scroll", update)
  }, [])

  return (
    <>
      <header className={`${styles.header} ${scrolled ? styles.scrolled : ""}`}>
        <div className={styles.capsule}>
          <nav className={styles.nav} aria-label={t.nav.main}>
            {NAV_ROUTES.map((route) => (
              <NavLink key={route} to={to(route)}>{t.nav[route]}</NavLink>
            ))}
          </nav>
          <div className={styles.narrowLanguage}>
            <LanguageSwitch />
          </div>
          <Link to={to("home")} className={styles.logo} aria-label={`${t.site.name}, ${t.nav.home}`}>
            <img src={logo} alt="" width="48" height="38" />
          </Link>
          <div className={styles.tools}>
            <div className={styles.wide}>
              <LanguageSwitch />
            </div>
            <a href={CLINIC.phoneHref} className={`${styles.plain} ${styles.phone} numbers`}>{CLINIC.phone}</a>
            <NavLink to={account.to} className={`${styles.plain} ${styles.wide}`}>{account.label}</NavLink>
            {!isStaff && (
              <Button to={to("book")} size="small" className={styles.book}>{t.actions.book}</Button>
            )}
            <button type="button" className={styles.burger} onClick={() => setMenuOpen(true)} aria-haspopup="dialog">
              <span className="sr-only">{t.nav.menu}</span>
              <i aria-hidden="true" />
            </button>
          </div>
        </div>
      </header>
      {menuOpen && <MobileMenu account={account} onClose={closeMenu} />}
    </>
  )
}
