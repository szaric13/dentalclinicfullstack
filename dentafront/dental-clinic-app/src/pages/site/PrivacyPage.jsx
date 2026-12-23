import { PRIVACY } from "../../content/privacy.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { formatDate } from "../../lib/dates.js"
import Page from "../../components/Page.jsx"
import { BulletList, Row, Rows } from "../../components/Rows.jsx"
import styles from "./PrivacyPage.module.css"

export default function PrivacyPage() {
  const { lang, t } = useLanguage()
  const { intro, sections } = PRIVACY[lang]
  return (
    <Page title={t.privacy.title} description={t.privacy.description} route="privacy">
      <article className="wrap page">
        <h1 className="title-long">{t.privacy.title}</h1>
        <p className={`lead ${styles.intro}`}>{intro}</p>
        <p className={styles.updated}>
          {t.privacy.updated} <time dateTime={PRIVACY.updated}>{formatDate(PRIVACY.updated, lang)}</time>
        </p>
        <Rows>
          {sections.map(({ title, blocks }, i) => (
            <Row key={title} number={i + 1} title={title}>
              {blocks.map((block, n) => (block.list ? <BulletList key={n} items={block.list} /> : <p key={n}>{block.p}</p>))}
            </Row>
          ))}
        </Rows>
      </article>
    </Page>
  )
}
