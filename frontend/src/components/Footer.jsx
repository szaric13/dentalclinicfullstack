import { NavLink } from "react-router-dom"
import logo from "../assets/logo.svg"
import { CLINIC } from "../content/clinic.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { NAV_ROUTES } from "../i18n/routes.js"
import { useAuth } from "../lib/AuthContext.jsx"
import styles from "./Footer.module.css"

export default function Footer() {
  const { t, to } = useLanguage()
  const { isPatient, isStaff } = useAuth()
  return (
    <footer className={styles.footer}>
      <div className="wrap">
        <div className={styles.brand}>
          <img src={logo} alt="" width="85" height="68" />
          <p>
            {t.site.nameLines[0]}
            <br />
            {t.site.nameLines[1]}
          </p>
        </div>
        <div className={styles.card}>
          <div className={styles.address}>
            <h2>{t.common.address}</h2>
            <address>
              {CLINIC.street}
              <br />
              {CLINIC.city}
            </address>
            <a href={CLINIC.maps} target="_blank" rel="noreferrer">{t.common.map}</a>
          </div>
          <a
            className={styles.instagram}
            href={CLINIC.instagram.href}
            target="_blank"
            rel="noreferrer"
            aria-label={`Instagram ${CLINIC.instagram.handle}, ${t.common.newTab}`}
          >
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" aria-hidden="true">
              <rect x="3" y="3" width="18" height="18" rx="5" />
              <circle cx="12" cy="12" r="4" />
              <circle cx="17.2" cy="6.8" r="0.9" fill="currentColor" stroke="none" />
            </svg>
          </a>
          <div className={styles.contact}>
            <h2>{t.common.contact}</h2>
            <a href={CLINIC.phoneHref} className="numbers">{CLINIC.phone}</a>
            <a href={`mailto:${CLINIC.email}`}>{CLINIC.email}</a>
          </div>
        </div>
        <div className={styles.base}>
          <nav aria-label={t.site.name}>
            {NAV_ROUTES.map((route) => (
              <NavLink key={route} to={to(route)}>{t.nav[route]}</NavLink>
            ))}
            <NavLink to={to("privacy")}>{t.nav.privacy}</NavLink>
            {!isPatient && !isStaff && <NavLink to="/doctor">{t.auth.login.staff}</NavLink>}
          </nav>
          <p>© {t.site.name}</p>
        </div>
      </div>
    </footer>
  )
}
