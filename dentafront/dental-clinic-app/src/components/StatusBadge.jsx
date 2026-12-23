import { useLanguage } from "../i18n/LanguageContext.jsx"
import styles from "./StatusBadge.module.css"

export default function StatusBadge({ status }) {
  const { t } = useLanguage()
  return <span className={`${styles.badge} ${styles[status]}`}>{t.patient.status[status]}</span>
}
