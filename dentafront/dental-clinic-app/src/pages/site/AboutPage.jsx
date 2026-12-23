import { CLINIC } from "../../content/clinic.js"
import { GALLERY, PORTRAITS } from "../../content/photos.js"
import { useLoad } from "../../hooks/useLoad.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { formatDate } from "../../lib/dates.js"
import { formatRating } from "../../lib/format.js"
import { publicApi } from "../../lib/services.js"
import Arrow from "../../components/Arrow.jsx"
import Button from "../../components/Button.jsx"
import Page from "../../components/Page.jsx"
import Photo from "../../components/Photo.jsx"
import Stars from "../../components/Stars.jsx"
import styles from "./AboutPage.module.css"

const PEOPLE = [
  { name: "dr Nenad Zarić", role: "dentist", years: 25, photo: PORTRAITS.nenad },
  { name: "Tanja Lekić", role: "nurse", years: 16, photo: PORTRAITS.tanja },
]
const LONGEST = Math.max(...PEOPLE.map((person) => person.years))
const SHOWN_REVIEWS = 6

export default function AboutPage() {
  const { t } = useLanguage()
  return (
    <Page title={t.about.title} description={t.about.description} route="about">
      <Opening />
      <Experience />
      <Team />
      <Reviews />
      <Town />
    </Page>
  )
}

function Opening() {
  const { lang, t } = useLanguage()
  const door = GALLERY[1]
  return (
    <section className={`wrap ${styles.opening}`}>
      <div>
        <h1 className={styles.headline}>
          {t.about.headlineLines.map((line) => <span key={line}>{line} </span>)}
        </h1>
        <p className={styles.lead}>{t.about.lead}</p>
      </div>
      <Photo photo={door} alt={door[lang]} sizes="(max-width: 1023px) 100vw, 40vw" eager className={styles.door} />
    </section>
  )
}

/** Two careers as lines on one scale of years, both ending at the opening of the practice. */
function Experience() {
  const { t } = useLanguage()
  return (
    <section className={`${styles.experience} on-dark`}>
      <div className="wrap">
        <h2 className={styles.label}>{t.about.experience}</h2>
        <div className={styles.timeline}>
          <ul className={styles.careers}>
            {PEOPLE.map((person) => (
              <li key={person.name} style={{ "--start": `${(1 - person.years / LONGEST) * 100}%` }}>
                <p className={styles.years}>
                  <strong className="numbers">{person.years}<sup>+</sup></strong> {t.about.years}
                </p>
                <i aria-hidden="true" />
                <p className={styles.careerName}>{person.name}</p>
              </li>
            ))}
          </ul>
          <p className={styles.opened}>
            <strong className="numbers">2026</strong>
            <span>{t.about.opened}</span>
          </p>
        </div>
        <p className={styles.note}>{t.about.experienceNote}</p>
      </div>
    </section>
  )
}

function Team() {
  const { t } = useLanguage()
  return (
    <section className={styles.team}>
      <div className="wrap">
        <div className={styles.teamHead}>
          <h2 className="h2">{t.about.teamTitle}</h2>
          <p>{t.about.teamText}</p>
        </div>
        <ul className={styles.people}>
          {PEOPLE.map((person) => (
            <li key={person.name}>
              <Photo photo={person.photo} alt={person.name} sizes="(max-width: 767px) 100vw, 45vw" />
              <h3>{person.name}</h3>
              <p className="soft">{t.about[person.role]}</p>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}

/** Appears once patients have left reviews; an empty or failed list is not worth a visitor's attention. */
function Reviews() {
  const { lang, t } = useLanguage()
  const { data: reviews } = useLoad(async () => {
    const doctors = await publicApi.doctors()
    const lists = await Promise.all(doctors.map((doctor) => publicApi.reviews(doctor.id)))
    return lists.flat().sort((a, b) => b.createdAt.localeCompare(a.createdAt))
  })
  if (!reviews?.length) return null
  const average = reviews.reduce((sum, review) => sum + review.rating, 0) / reviews.length
  return (
    <section className={`wrap ${styles.reviews}`}>
      <div>
        <h2 className="h2">{t.about.reviews}</h2>
        <p className={styles.average}>
          <strong className="numbers">{formatRating(average, lang)}</strong> <Stars value={average} size={22} />
        </p>
        <p className="soft">{t.about.reviewsCount(reviews.length)}</p>
      </div>
      <ul>
        {reviews.filter((review) => review.comment).slice(0, SHOWN_REVIEWS).map((review) => (
          <li key={review.id}>
            <p>{review.comment}</p>
            <p className={styles.reviewMeta}>
              <Stars value={review.rating} size={15} /> <span>{formatDate(review.createdAt, lang)}</span>
            </p>
          </li>
        ))}
      </ul>
    </section>
  )
}

function Town() {
  const { lang, t, to } = useLanguage()
  const photos = [GALLERY[0], GALLERY[3], GALLERY[2]]
  return (
    <section className={`wrap ${styles.town}`}>
      <div className={styles.townText}>
        <h2 className="h2">{t.about.townTitle}</h2>
        {t.about.town.map((paragraph) => <p key={paragraph}>{paragraph}</p>)}
        <div className={styles.townActions}>
          <Button to={to("book")}>{t.actions.book}</Button>
          <Button variant="soft" href={CLINIC.phoneHref}>{t.actions.callNumber(CLINIC.phone)}</Button>
        </div>
      </div>
      <div className={styles.preview}>
        <h2 className={styles.previewTitle}>{t.about.inside}</h2>
        <div className={styles.previewPhotos}>
          {photos.map((photo, i) => (
            <Photo key={photo.src} photo={photo} alt={photo[lang]} sizes={i ? "25vw" : "(max-width: 767px) 100vw, 50vw"} />
          ))}
        </div>
        <Button variant="soft" to={to("gallery")}>{t.about.gallery} <Arrow /></Button>
      </div>
    </section>
  )
}
