import { Star } from "lucide-react"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import styles from "./Stars.module.css"

export default function Stars({ value, size = 18 }) {
  const { t } = useLanguage()
  return (
    <span className={styles.stars} role="img" aria-label={t.patient.appointments.stars(value)}>
      {[1, 2, 3, 4, 5].map((n) => (
        <Star key={n} size={size} strokeWidth={1.5} className={n <= Math.round(value) ? styles.full : ""} />
      ))}
    </span>
  )
}
