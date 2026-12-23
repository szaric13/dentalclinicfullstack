import { CLINIC } from "../content/clinic.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import Button from "./Button.jsx"
import styles from "./BookingCard.module.css"

/** The invitation at the end of an area or an article. For emergencies it leads to the phone only. */
export default function BookingCard({ urgent }) {
  const { t, to } = useLanguage()
  return (
    <div className={`surface ${styles.card}`}>
      <p>{urgent ? t.area.urgentText : t.area.bookingText}</p>
      <div className={styles.actions}>
        {!urgent && <Button to={to("book")}>{t.actions.book}</Button>}
        <Button variant={urgent ? "primary" : "soft"} href={CLINIC.phoneHref}>
          {t.actions.callNumber(CLINIC.phone)}
        </Button>
      </div>
    </div>
  )
}
