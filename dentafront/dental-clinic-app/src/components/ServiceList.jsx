import { useLanguage } from "../i18n/LanguageContext.jsx"
import { formatDuration, formatPrice } from "../lib/format.js"
import Button from "./Button.jsx"
import styles from "./ServiceList.module.css"

/** Services of the clinic's database, which can be booked online. */
export default function ServiceList({ services }) {
  const { t, to } = useLanguage()
  return (
    <ul className={styles.list}>
      {services.map((service) => (
        <li key={service.id}>
          <div>
            <h3 className="h3">{service.name}</h3>
            {service.description && <p>{service.description}</p>}
          </div>
          <p className={`${styles.facts} numbers`}>
            <span>{formatDuration(service.durationMinutes)}</span>
            <span>{formatPrice(service.price) ?? t.common.priceOnRequest}</span>
          </p>
          <Button
            variant="soft"
            size="small"
            to={`${to("book")}?service=${service.id}`}
            aria-label={t.services.bookServiceLabel(service.name)}
          >
            {t.services.bookService}
          </Button>
        </li>
      ))}
    </ul>
  )
}
