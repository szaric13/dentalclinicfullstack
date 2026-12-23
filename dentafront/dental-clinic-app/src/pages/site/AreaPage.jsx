import { Link, useParams } from "react-router-dom"
import areas from "../../content/areas.json"
import { useServices } from "../../hooks/useServices.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { areaKeyOf } from "../../lib/areas.js"
import BookingCard from "../../components/BookingCard.jsx"
import Crumbs from "../../components/Crumbs.jsx"
import Page from "../../components/Page.jsx"
import { BulletList, Row, Rows } from "../../components/Rows.jsx"
import ServiceList from "../../components/ServiceList.jsx"
import NotFoundPage from "./NotFoundPage.jsx"
import styles from "./AreaPage.module.css"

export default function AreaPage() {
  const { slug } = useParams()
  const { lang, t, to } = useLanguage()
  const { data: services } = useServices()
  const index = areas.findIndex((area) => area[lang].slug === slug)
  if (index < 0) return <NotFoundPage />

  const area = areas[index]
  const text = area[lang]
  const bookable = (services || []).filter((service) => areaKeyOf(service) === area.key)
  const neighbours = [areas[index - 1], areas[index + 1]]
  return (
    <Page
      title={text.name}
      description={text.description}
      route="area"
      slugs={{ sr: area.sr.slug, en: area.en.slug }}
    >
      <article className="wrap page">
        <Crumbs parents={[[to("services"), t.services.title]]} current={text.name} />
        <p className={`${styles.position} numbers`}>{t.area.position(index + 1, areas.length)}</p>
        <h1 className={`title-long ${styles.title}`}>{text.name}</h1>
        <p className={`lead ${styles.lead}`}>{text.summary}</p>

        <Rows>
          <Row number={1} title={t.area.about}>
            {text.about.map((paragraph) => <p key={paragraph}>{paragraph}</p>)}
          </Row>
          <Row number={2} title={t.area.includes}>
            <BulletList items={text.includes} />
          </Row>
          <Row number={3} title={t.area.booking}>
            {bookable.length > 0 && <ServiceList services={bookable} />}
            <BookingCard urgent={area.key === "emergency"} />
            <p className={styles.note}>{t.common.disclaimer}</p>
          </Row>
        </Rows>

        <nav className={styles.pager} aria-label={t.area.all}>
          {neighbours.map((neighbour, i) =>
            neighbour ? (
              <Link key={neighbour.key} to={to("area", neighbour[lang].slug)} className={i ? styles.next : ""}>
                <small>{i ? t.area.next : t.area.previous}</small>
                <span>{neighbour[lang].name}</span>
              </Link>
            ) : (
              <span key={i} />
            )
          )}
        </nav>
      </article>
    </Page>
  )
}
