import { useEffect, useRef, useState } from "react"
import { Link } from "react-router-dom"
import { CLINIC } from "../../content/clinic.js"
import { MAP } from "../../content/photos.js"
import { useForm } from "../../hooks/useForm.js"
import { useLoad } from "../../hooks/useLoad.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { fill } from "../../lib/format.js"
import { publicApi } from "../../lib/services.js"
import { isEmail } from "../../lib/validation.js"
import Arrow from "../../components/Arrow.jsx"
import Button from "../../components/Button.jsx"
import { Checkbox, TextArea, TextField } from "../../components/Field.jsx"
import Hours from "../../components/Hours.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import Photo from "../../components/Photo.jsx"
import styles from "./ContactPage.module.css"

const EMPTY = { name: "", email: "", phone: "", message: "", consent: false, website: "" }

export default function ContactPage() {
  const { t } = useLanguage()
  // The form is offered only while the server can deliver messages; until it answers, room is kept for it.
  const { data: form, loading } = useLoad(publicApi.contactForm)
  const withForm = loading || form?.available
  return (
    <Page title={t.contact.title} description={t.contact.description} route="contact">
      <div className="wrap page">
        <div className={styles.head}>
          <h1 className="title">{t.contact.title}</h1>
          <div>
            <p className="lead">{t.contact.tagline}</p>
            <p className={styles.intro}>{withForm ? t.contact.intro : t.contact.introNoForm}</p>
          </div>
        </div>
        <div className={styles.columns}>
          {loading && <div className={styles.card} aria-hidden="true" />}
          {form?.available && <MessageForm />}
          {!withForm && <PhoneCard />}
          <Details withPhone={withForm} />
        </div>
        <Location />
      </div>
    </Page>
  )
}

function MessageForm() {
  const { t, to } = useLanguage()
  const [sentTo, setSentTo] = useState(null)
  const form = useForm({
    initial: EMPTY,
    validate: (values) => {
      const errors = {}
      if (!values.name.trim()) errors.name = t.contact.errors.name
      if (!isEmail(values.email)) errors.email = t.contact.errors.email
      if (!values.message.trim()) errors.message = t.contact.errors.message
      if (!values.consent) errors.consent = t.contact.errors.consent
      return errors
    },
    onSubmit: async (values) => {
      await publicApi.sendMessage(values)
      setSentTo(values.email.trim())
    },
  })
  const phone = <a key="phone" className="link numbers" href={CLINIC.phoneHref}>{CLINIC.phone}</a>

  if (sentTo) {
    return (
      <Sent>
        <p>{t.contact.sentText(sentTo)}</p>
        <p className="soft">{fill(t.contact.sentUrgent, { phone })}</p>
        <Button
          variant="soft"
          size="small"
          onClick={() => {
            form.reset()
            setSentTo(null)
          }}
        >
          {t.contact.another}
        </Button>
      </Sent>
    )
  }
  return (
    <form className={styles.card} onSubmit={form.submit} noValidate>
      <h2 className={styles.cardTitle}>{t.contact.formTitle}</h2>
      <TextField label={t.contact.name} autoComplete="name" maxLength={120} {...form.field("name")} />
      <div className={styles.pair}>
        <TextField label={t.common.email} type="email" autoComplete="email" maxLength={255} {...form.field("email")} />
        <TextField label={t.common.phone} type="tel" autoComplete="tel" maxLength={30} optional {...form.field("phone")} />
      </div>
      <TextArea label={t.contact.message} hint={t.contact.messageHint} maxLength={2000} {...form.field("message")} />
      {/* People do not see this field; programs that fill in every form give themselves away. */}
      <div className="sr-only" aria-hidden="true">
        <input type="text" tabIndex={-1} autoComplete="off" {...bare(form.field("website"))} />
      </div>
      <Checkbox {...form.field("consent")}>
        {fill(t.contact.consent, {
          privacy: <Link key="privacy" className="link" to={to("privacy")}>{t.contact.consentLink}</Link>,
        })}
      </Checkbox>
      {form.failure && (
        <Notice kind="error"><p>{form.failure} {fill(t.contact.failed, { phone })}</p></Notice>
      )}
      <div className={styles.submit}>
        <Button type="submit" busy={form.busy}>{t.contact.submit}</Button>
        <p>{t.contact.note}</p>
      </div>
    </form>
  )
}

const bare = ({ error: _, ...input }) => input

function Sent({ children }) {
  const { t } = useLanguage()
  const heading = useRef(null)
  // The form that had the focus is gone.
  useEffect(() => heading.current.focus(), [])
  return (
    <div className={styles.card}>
      <h2 ref={heading} tabIndex={-1} className={styles.sentTitle}>{t.contact.sentTitle}</h2>
      {children}
    </div>
  )
}

function PhoneCard() {
  const { t, to } = useLanguage()
  return (
    <section className={`surface ${styles.phoneCard}`}>
      <h2 className={styles.cardTitle}>{t.contact.quickest}</h2>
      <a href={CLINIC.phoneHref} className={`${styles.phone} numbers`}>{CLINIC.phone}</a>
      <p>{t.contact.elseWrite}</p>
      <div>
        <Button href={`mailto:${CLINIC.email}`}>{t.contact.writeEmail}</Button>
        <Button variant="soft" to={to("book")}>{t.actions.book}</Button>
      </div>
    </section>
  )
}

function Details({ withPhone }) {
  const { t } = useLanguage()
  return (
    <section aria-label={t.contact.practice}>
      {withPhone && (
        <>
          <p>{t.contact.quickest}</p>
          <a href={CLINIC.phoneHref} className={`${styles.phone} numbers`}>{CLINIC.phone}</a>
        </>
      )}
      <dl className={styles.facts}>
        <div>
          <dt>{t.common.email}</dt>
          <dd><a className="link" href={`mailto:${CLINIC.email}`}>{CLINIC.email}</a></dd>
        </div>
        <div>
          <dt>{t.common.address}</dt>
          <dd>
            <address>{CLINIC.street}<br />{CLINIC.city}</address>
          </dd>
        </div>
        <div>
          <dt>Instagram</dt>
          <dd>
            <a className="link" href={CLINIC.instagram.href} target="_blank" rel="noreferrer">
              {CLINIC.instagram.handle}
            </a>
          </dd>
        </div>
      </dl>
      <h2 className={styles.hoursTitle}>{t.common.hours}</h2>
      <Hours className={styles.hours} />
    </section>
  )
}

function Location() {
  const { t } = useLanguage()
  return (
    <section className={styles.location}>
      <Photo photo={MAP} alt={t.contact.mapAlt} sizes="(max-width: 1344px) 100vw, 1344px" className={styles.map} />
      <div className={styles.locationCard}>
        <h2>{t.contact.findUs}</h2>
        <p>{t.contact.findUsText}</p>
        <Button href={CLINIC.directions} target="_blank" rel="noreferrer">{t.contact.directions} <Arrow to="out" /></Button>
      </div>
      <p className={styles.credit}>{t.contact.mapCredit}</p>
    </section>
  )
}
