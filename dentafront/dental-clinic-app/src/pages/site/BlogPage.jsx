import { Link } from "react-router-dom"
import { ARTICLES, AUTHOR } from "../../content/articles.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { areaByKey } from "../../lib/areas.js"
import { formatDate } from "../../lib/dates.js"
import Arrow from "../../components/Arrow.jsx"
import Page from "../../components/Page.jsx"
import styles from "./BlogPage.module.css"

export default function BlogPage() {
  const { lang, t, to } = useLanguage()
  return (
    <Page title={t.blog.title} description={t.blog.description} route="blog">
      <div className="wrap page">
        <h1 className="title">{t.blog.title}</h1>
        <p className={`lead ${styles.tagline}`}>{t.blog.tagline}</p>
        <ul className={styles.list}>
          {ARTICLES.map((article) => {
            const text = article[lang]
            return (
              <li key={text.slug}>
                <p className={styles.area}>{areaByKey(article.area)[lang].name}</p>
                <div>
                  <h2><Link to={to("post", text.slug)}>{text.title}</Link></h2>
                  <p className={styles.subtitle}>{text.subtitle}</p>
                  <p className={styles.details}>
                    <time dateTime={article.published}>{formatDate(article.published, lang)}</time>
                    <span>{AUTHOR}</span>
                    <span>{t.blog.minutes(text.minutes)}</span>
                  </p>
                  <p className={styles.more} aria-hidden="true">{t.blog.read} <Arrow /></p>
                </div>
              </li>
            )
          })}
        </ul>
      </div>
    </Page>
  )
}
