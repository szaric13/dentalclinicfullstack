import { Link, useLocation } from "react-router-dom"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { pathTo } from "../i18n/routes.js"
import styles from "./LanguageSwitch.module.css"

const LANGUAGES = [
  ["sr", "SR", "Srpski", "sr-Latn"],
  ["en", "EN", "English", "en"],
]

/** Leads to the same page in the other language. */
export default function LanguageSwitch() {
  const { lang, t, current } = useLanguage()
  const { search, state } = useLocation()
  return (
    <nav className={styles.switch} aria-label={t.nav.language}>
      {LANGUAGES.map(([code, short, name, tag]) => (
        <Link
          key={code}
          to={(current ? pathTo(code, current.route, current.slugs?.[code]) : pathTo(code, "home")) + search}
          state={state}
          lang={tag}
          aria-current={code === lang ? "true" : undefined}
        >
          {short}<span className="sr-only"> {name}</span>
        </Link>
      ))}
    </nav>
  )
}
