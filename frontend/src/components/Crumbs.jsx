import { Link } from "react-router-dom"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import styles from "./Crumbs.module.css"

/** @param parents pairs of address and name, from the top */
export default function Crumbs({ parents, current }) {
  const { t } = useLanguage()
  return (
    <nav className={styles.crumbs} aria-label={t.nav.path}>
      <ol>
        {parents.map(([to, name]) => (
          <li key={to}><Link to={to}>{name}</Link></li>
        ))}
        <li aria-current="page">{current}</li>
      </ol>
    </nav>
  )
}
