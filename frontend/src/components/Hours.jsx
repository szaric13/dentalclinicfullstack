import { CLINIC } from "../content/clinic.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"

export default function Hours({ className }) {
  const { t } = useLanguage()
  return (
    <dl className={className} aria-label={t.common.hours}>
      <div><dt>{t.common.weekdays}</dt><dd className="numbers">{CLINIC.hours.weekdays}</dd></div>
      <div><dt>{t.common.saturday}</dt><dd className="numbers">{CLINIC.hours.saturday}</dd></div>
      <div><dt>{t.common.sunday}</dt><dd>{t.common.closed}</dd></div>
    </dl>
  )
}
