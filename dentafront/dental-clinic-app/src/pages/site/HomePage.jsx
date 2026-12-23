import { Helmet } from "react-helmet-async"
import { Link } from "react-router-dom"
import areas from "../../content/areas.json"
import { CLINIC } from "../../content/clinic.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { fill } from "../../lib/format.js"
import Arrow from "../../components/Arrow.jsx"
import Button from "../../components/Button.jsx"
import Hours from "../../components/Hours.jsx"
import Page from "../../components/Page.jsx"
import Hero from "./Hero.jsx"
import styles from "./HomePage.module.css"

/** Tells search engines what they show next to the map: address, phone and hours. */
const STRUCTURED_DATA = JSON.stringify({
  "@context": "https://schema.org",
  "@type": "Dentist",
  name: CLINIC.name,
  url: "https://drzaric.rs/",
  image: "https://drzaric.rs/og/stomatoloska-ordinacija-dr-zaric.jpg",
  telephone: CLINIC.phoneHref.replace("tel:", ""),
  email: CLINIC.email,
  address: {
    "@type": "PostalAddress",
    streetAddress: CLINIC.street,
    postalCode: CLINIC.city.slice(0, 5),
    addressLocality: CLINIC.city.slice(6),
    addressCountry: "RS",
  },
  hasMap: CLINIC.maps,
  openingHours: [`Mo-Fr ${CLINIC.hours.weekdays.replace("–", "-")}`, `Sa ${CLINIC.hours.saturday.replace("–", "-")}`],
  sameAs: [CLINIC.instagram.href],
})

export default function HomePage() {
  const { t } = useLanguage()
  return (
    <Page title={t.home.title} description={t.home.description} route="home">
      <Helmet><script type="application/ld+json">{STRUCTURED_DATA}</script></Helmet>
      <Hero />
      <Practice />
      <div className={styles.sheet}>
        <Services />
        <Visit />
        <Questions />
      </div>
    </Page>
  )
}

function Practice() {
  const { t } = useLanguage()
  const { label, statement, doctor, nurse } = t.home.practice
  return (
    <section className={`${styles.practice} on-dark`}>
      <div className="wrap">
        <h2 className={styles.label}>{label}</h2>
        <p className={styles.statement}>{statement}</p>
        <div className={styles.columns}>
          <p>{doctor}</p>
          <p>{nurse}</p>
        </div>
      </div>
    </section>
  )
}

function Services() {
  const { lang, t, to } = useLanguage()
  return (
    <section className={`wrap ${styles.services}`}>
      <div className={styles.servicesHead}>
        <h2 className="h2">{t.home.services.title}</h2>
        <Button variant="soft" to={to("services")}>{t.home.services.all} <Arrow /></Button>
      </div>
      <ul className={styles.areas}>
        {areas.map((area) => (
          <li key={area.key}>
            <span className={styles.bead} aria-hidden="true" />
            <h3 className="h3"><Link to={to("area", area[lang].slug)}>{area[lang].short}</Link></h3>
            <p>{area[lang].summary}</p>
          </li>
        ))}
      </ul>
    </section>
  )
}

function Visit() {
  const { t, to } = useLanguage()
  const { title, steps, urgent } = t.home.visit
  return (
    <section className={`wrap ${styles.visit}`}>
      <div className={`surface ${styles.visitSurface}`}>
        <div>
          <h2 className="h2">{title}</h2>
          <ol className={styles.steps}>
            {steps.map(([name, text]) => (
              <li key={name}>
                <h3 className="h3">{name}</h3>
                <p>{text}</p>
              </li>
            ))}
          </ol>
          <Button to={to("book")} className={styles.visitAction}>{t.actions.book}</Button>
        </div>
        <div className={styles.practical}>
          <Hours className={styles.hours} />
          <address>
            {CLINIC.street}, {CLINIC.city}
            <a className="link" href={CLINIC.maps} target="_blank" rel="noreferrer">{t.actions.openMaps}</a>
          </address>
          <p className={styles.urgent}>
            {urgent}
            <a href={CLINIC.phoneHref} className="numbers">{CLINIC.phone}</a>
          </p>
        </div>
      </div>
    </section>
  )
}

function Questions() {
  const { t, to } = useLanguage()
  const links = {
    phone: <a key="phone" className="link numbers" href={CLINIC.phoneHref}>{CLINIC.phone}</a>,
    email: <a key="email" className="link" href={`mailto:${CLINIC.email}`}>{CLINIC.email}</a>,
    map: <a key="map" className="link" href={CLINIC.maps} target="_blank" rel="noreferrer">{t.actions.openMaps}</a>,
    contact: <Link key="contact" className="link" to={to("contact")}>{t.home.faq.contactLink}</Link>,
  }
  return (
    <section className={`wrap ${styles.questions}`}>
      <h2 className="h2">{t.home.faq.title}</h2>
      <div>
        {t.home.faq.items.map(([question, answer]) => (
          <details key={question} className={styles.question}>
            <summary>{question}<i aria-hidden="true" /></summary>
            <p>{fill(answer, links)}</p>
          </details>
        ))}
      </div>
    </section>
  )
}
