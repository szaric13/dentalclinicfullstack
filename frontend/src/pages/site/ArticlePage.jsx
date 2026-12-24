import { Link, useParams } from "react-router-dom"
import { ARTICLES, AUTHOR } from "../../content/articles.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { areaByKey } from "../../lib/areas.js"
import { formatDate } from "../../lib/dates.js"
import BookingCard from "../../components/BookingCard.jsx"
import Crumbs from "../../components/Crumbs.jsx"
import Page from "../../components/Page.jsx"
import { BulletList, Row, Rows } from "../../components/Rows.jsx"
import NotFoundPage from "./NotFoundPage.jsx"
import styles from "./ArticlePage.module.css"

export default function ArticlePage() {
  const { slug } = useParams()
  const { lang, t, to } = useLanguage()
  const article = ARTICLES.find((candidate) => candidate[lang].slug === slug)
  if (!article) return <NotFoundPage />

  const text = article[lang]
  const area = areaByKey(article.area)[lang]
  return (
    <Page
      title={text.title}
      description={text.description}
      route="post"
      slugs={{ sr: article.sr.slug, en: article.en.slug }}
    >
      <article className="wrap page">
        <Crumbs parents={[[to("blog"), t.blog.title]]} current={text.title} />
        <header className={styles.head}>
          <h1 className="title-long">{text.title}</h1>
          <p className="lead">{text.subtitle}</p>
          <dl>
            <div><dt>{t.blog.author}</dt><dd>{AUTHOR}</dd></div>
            <div>
              <dt>{t.blog.published}</dt>
              <dd><time dateTime={article.published}>{formatDate(article.published, lang)}</time></dd>
            </div>
            <div><dt>{t.blog.reading}</dt><dd>{t.blog.minutes(text.minutes)}</dd></div>
          </dl>
        </header>

        <div className={styles.intro}>
          {text.intro.map((paragraph) => <p key={paragraph}>{paragraph}</p>)}
        </div>

        <Rows>
          {text.sections.map((section) => (
            <Row key={section.title} title={section.title}>
              {section.blocks.map((block, i) => <Block key={i} block={block} />)}
            </Row>
          ))}
          <Row title={t.area.booking}>
            <BookingCard />
            <p>{t.blog.areaLabel} <Link className="link" to={to("area", area.slug)}>{area.name}</Link></p>
            <p className={styles.note}>{t.common.disclaimer}</p>
          </Row>
        </Rows>

        <aside className={styles.related} aria-labelledby="related">
          <h2 id="related" className="h3">{t.blog.related}</h2>
          <ul>
            {ARTICLES.filter((other) => other !== article).map((other) => (
              <li key={other[lang].slug}>
                <Link to={to("post", other[lang].slug)}>
                  <small>{areaByKey(other.area)[lang].name}</small>
                  <span>{other[lang].title}</span>
                </Link>
              </li>
            ))}
          </ul>
        </aside>
      </article>
    </Page>
  )
}

function Block({ block }) {
  if (block.list) return <BulletList items={block.list} />
  if (block.quote) return <blockquote className={styles.quote}>{block.quote}</blockquote>
  return <p>{block.p}</p>
}
