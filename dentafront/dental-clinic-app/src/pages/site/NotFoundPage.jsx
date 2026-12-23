import { CLINIC } from "../../content/clinic.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import Button from "../../components/Button.jsx"
import Page from "../../components/Page.jsx"
import styles from "./NotFoundPage.module.css"

export default function NotFoundPage() {
  const { t, to } = useLanguage()
  return (
    <Page title={t.notFound.title} route="home" noindex>
      <div className="wrap page">
        <h1 className="title-long">{t.notFound.headline}</h1>
        <div className={`surface ${styles.card}`}>
          <p>{t.notFound.text}</p>
          <div>
            <Button to={to("services")}>{t.notFound.services}</Button>
            <Button variant="soft" href={CLINIC.phoneHref}>{t.actions.callNumber(CLINIC.phone)}</Button>
          </div>
        </div>
      </div>
    </Page>
  )
}
