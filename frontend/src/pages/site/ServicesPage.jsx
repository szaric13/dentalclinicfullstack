import { useId, useRef, useState } from "react"
import { Link } from "react-router-dom"
import areas from "../../content/areas.json"
import { CLINIC } from "../../content/clinic.js"
import { useServices } from "../../hooks/useServices.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import Button from "../../components/Button.jsx"
import Arrow from "../../components/Arrow.jsx"
import { LoadError, Loading } from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import ServiceList from "../../components/ServiceList.jsx"
import Tooth from "../../tooth/Tooth.jsx"
import styles from "./ServicesPage.module.css"

export default function ServicesPage() {
  const { t } = useLanguage()
  return (
    <Page title={t.services.title} description={t.services.description} route="services">
      <div className="wrap page">
        <h1 className="title">{t.services.title}</h1>
        <Explorer />
        <Bookable />
      </div>
    </Page>
  )
}

/** The areas as a list and as places on a tooth; each side shows what is chosen on the other. */
function Explorer() {
  const { lang, t, to } = useLanguage()
  const [open, setOpen] = useState(null)
  const [hovered, setHovered] = useState(null)
  const itemRefs = useRef({})
  const id = useId()
  const active = areas.find((area) => area.key === (hovered ?? open))

  // Several areas share a part of the tooth, so repeated clicks go through them.
  const pick = (part) => {
    const candidates = areas.filter((area) => area.tooth === part)
    if (candidates.length === 0) return
    const next = candidates[(candidates.findIndex((area) => area.key === open) + 1) % candidates.length]
    setOpen(next.key)
    itemRefs.current[next.key]?.scrollIntoView({ block: "nearest", behavior: "smooth" })
  }

  return (
    <div className={styles.explorer}>
      <ol className={styles.list} onMouseLeave={() => setHovered(null)}>
        {areas.map((area, i) => (
          <li
            key={area.key}
            ref={(element) => (itemRefs.current[area.key] = element)}
            className={active === area ? styles.active : ""}
            onMouseEnter={() => setHovered(area.key)}
          >
            <h2>
              <button
                type="button"
                aria-expanded={open === area.key}
                aria-controls={`${id}-${area.key}`}
                onClick={() => setOpen(open === area.key ? null : area.key)}
              >
                <span className={`${styles.number} numbers`}>{String(i + 1).padStart(2, "0")}</span>
                <span className={styles.name}>{area[lang].name}</span>
                <i aria-hidden="true" />
              </button>
            </h2>
            <div id={`${id}-${area.key}`} className={styles.panel} hidden={open !== area.key}>
              <p>{area[lang].summary}</p>
              <Link className={`link ${styles.open}`} to={to("area", area[lang].slug)}>
                {t.services.openArea}
                <span className="sr-only">: {area[lang].name}</span> <Arrow />
              </Link>
            </div>
          </li>
        ))}
      </ol>
      <div className={styles.lensColumn}>
        <div className={styles.lens}>
          <span className={`${styles.halo} ${active?.tooth === "whole" ? styles.haloOn : ""}`} />
          <Tooth zone={active?.tooth} onPick={pick} label={t.services.tooth} />
        </div>
        <p className={styles.hint}>{t.services.hint}</p>
      </div>
    </div>
  )
}

function Bookable() {
  const { t } = useLanguage()
  const { data: services, error, loading, reload } = useServices()
  return (
    <section className={styles.bookable}>
      <div className={styles.bookableHead}>
        <h2 className="h2">{t.services.onlineTitle}</h2>
        <p>{t.services.onlineIntro}</p>
      </div>
      {error && <LoadError message={t.services.onlineError} onRetry={reload} />}
      {loading && !services && <Loading />}
      {services?.length === 0 && <p>{t.services.onlineEmpty}</p>}
      {services?.length > 0 && <ServiceList services={services} />}
      <Button variant="soft" href={CLINIC.phoneHref} className={styles.call}>
        {t.actions.callNumber(CLINIC.phone)}
      </Button>
    </section>
  )
}
