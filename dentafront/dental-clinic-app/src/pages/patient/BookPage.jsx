import { useEffect, useMemo, useRef, useState } from "react"
import { Link, useSearchParams } from "react-router-dom"
import { CLINIC } from "../../content/clinic.js"
import { useLoad } from "../../hooks/useLoad.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { downloadCalendarFile } from "../../lib/calendar.js"
import { capitalize, formatMoment } from "../../lib/dates.js"
import { errorCode, errorText } from "../../lib/errors.js"
import { fill, formatDuration, formatPrice, fullName } from "../../lib/format.js"
import { patientApi, publicApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import { TextArea } from "../../components/Field.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import SlotPicker from "../../components/SlotPicker.jsx"
import styles from "./BookPage.module.css"

/** A doctor offers the services of the specializations written in their profile. */
function offers(doctor, service) {
  const required = service.specialization?.trim().toLowerCase()
  return Boolean(required) && (doctor.specialization || "").split(",").some((own) => own.trim().toLowerCase() === required)
}

export default function BookPage() {
  const { t } = useLanguage()
  const { data, error, loading, reload } = useLoad(async () => {
    const [services, doctors] = await Promise.all([publicApi.services(), publicApi.doctors()])
    // A service nobody offers could be chosen, but never booked.
    return { doctors, services: services.filter((service) => doctors.some((doctor) => offers(doctor, service))) }
  })
  const [booked, setBooked] = useState(null)

  return (
    <Page title={t.patient.book.title} route="book" noindex>
      <div className="wrap page">
        {booked ? (
          <Booked appointment={booked} />
        ) : (
          <>
            <h1 className="title-long">{t.patient.book.title}</h1>
            {loading && !data && <Loading />}
            {error && <div className={styles.message}><LoadError message={t.patient.book.loadFailed} onRetry={reload} /></div>}
            {data?.services.length === 0 && (
              <div className={styles.message}>
                <p>{t.patient.book.none}</p>
                <Button href={CLINIC.phoneHref}>{t.actions.callNumber(CLINIC.phone)}</Button>
              </div>
            )}
            {data?.services.length > 0 && <BookingForm {...data} onBooked={setBooked} />}
          </>
        )}
      </div>
    </Page>
  )
}

function BookingForm({ services, doctors, onBooked }) {
  const language = useLanguage()
  const { lang, t } = language
  const [params, setParams] = useSearchParams()
  const service = services.find((candidate) => String(candidate.id) === params.get("service")) ??
    (services.length === 1 ? services[0] : null)
  const candidates = useMemo(() => (service ? doctors.filter((doctor) => offers(doctor, service)) : []), [doctors, service])
  const [doctorId, setDoctorId] = useState(null)
  const doctor = candidates.find((candidate) => candidate.id === doctorId) ?? candidates[0]
  const [start, setStart] = useState(null)
  const [notes, setNotes] = useState("")
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState(null)
  const [refresh, setRefresh] = useState(0)

  const chooseService = (id) => {
    setParams({ service: id }, { replace: true, preventScrollReset: true })
    setStart(null)
    setFailure(null)
  }

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setFailure(null)
    try {
      onBooked(await patientApi.book({
        doctorId: doctor.id,
        serviceId: service.id,
        startDateTime: start,
        patientNotes: notes.trim() || null,
      }))
    } catch (error) {
      setFailure(errorText(error, language))
      if (errorCode(error) === "SLOT_UNAVAILABLE") {
        setStart(null)
        setRefresh(refresh + 1)
      }
    } finally {
      setBusy(false)
    }
  }

  const phone = <a key="phone" className="link numbers" href={CLINIC.phoneHref}>{CLINIC.phone}</a>
  return (
    <form className={styles.form} onSubmit={submit}>
      <div className={styles.steps}>
        <fieldset className={styles.step}>
          <legend className="h3">{t.patient.book.service}</legend>
          <div className={styles.options}>
            {services.map((option) => (
              <label key={option.id} className={styles.option}>
                <input
                  type="radio"
                  name="service"
                  checked={option === service}
                  onChange={() => chooseService(option.id)}
                />
                <span>
                  <b>{option.name}</b>
                  {option.description && <span>{option.description}</span>}
                </span>
                <span className={`${styles.facts} numbers`}>
                  {formatDuration(option.durationMinutes)}
                  <span>{formatPrice(option.price) ?? t.common.priceOnRequest}</span>
                </span>
              </label>
            ))}
          </div>
          <p className={styles.hint}>{fill(t.patient.book.serviceMissing, { phone })}</p>
        </fieldset>

        {candidates.length > 1 && (
          <fieldset className={styles.step}>
            <legend className="h3">{t.patient.book.doctor}</legend>
            <div className={styles.options}>
              {candidates.map((option) => (
                <label key={option.id} className={styles.option}>
                  <input
                    type="radio"
                    name="doctor"
                    checked={option === doctor}
                    onChange={() => {
                      setDoctorId(option.id)
                      setStart(null)
                    }}
                  />
                  <span><b>dr {fullName(option)}</b></span>
                </label>
              ))}
            </div>
          </fieldset>
        )}

        <section className={styles.step} aria-labelledby="time">
          <h2 id="time" className="h3">{t.patient.book.time}</h2>
          {service ? (
            <SlotPicker
              key={`${doctor.id}-${service.id}`}
              doctorId={doctor.id}
              serviceId={service.id}
              value={start}
              onChange={(slot) => {
                setStart(slot)
                setFailure(null)
              }}
              refresh={refresh}
            />
          ) : (
            <p className="soft">{t.patient.book.timeFirst}</p>
          )}
        </section>

        <section className={styles.step}>
          <TextArea
            label={t.patient.book.note}
            hint={t.patient.book.noteHint}
            maxLength={500}
            optional
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
          />
        </section>
      </div>

      <aside className={`surface ${styles.summary}`}>
        <h2 className="h3">{t.patient.book.summary}</h2>
        {service && start ? (
          <>
            <p className={styles.moment}>{capitalize(formatMoment(start, lang))}</p>
            <p>{service.name}, dr {fullName(doctor)}</p>
            <p className="soft numbers">
              {formatDuration(service.durationMinutes)}, {formatPrice(service.price) ?? t.common.priceOnRequest.toLowerCase()}
            </p>
          </>
        ) : (
          <p className="soft">{t.patient.book.summaryEmpty}</p>
        )}
        {failure && <Notice kind="error">{failure}</Notice>}
        <Button type="submit" busy={busy} disabled={!start}>{t.patient.book.submit}</Button>
      </aside>
    </form>
  )
}

function Booked({ appointment }) {
  const { lang, t, to } = useLanguage()
  const heading = useRef(null)
  useEffect(() => {
    heading.current.focus()
    window.scrollTo(0, 0)
  }, [])
  return (
    <>
      <h1 ref={heading} tabIndex={-1} className={`title-long ${styles.doneTitle}`}>{t.patient.book.doneTitle}</h1>
      <div className={`surface ${styles.done}`}>
        <p className={styles.moment}>{capitalize(formatMoment(appointment.start, lang))}</p>
        <p>{appointment.serviceName}, dr {appointment.doctorName}</p>
        <p>{t.patient.book.doneText}</p>
        <div className={styles.doneActions}>
          <Button to={to("appointments")}>{t.patient.book.doneAppointments}</Button>
          <Button variant="soft" onClick={() => downloadCalendarFile(appointment)}>{t.patient.appointments.calendar}</Button>
        </div>
        <p className="soft">
          {CLINIC.street}, {CLINIC.city}.{" "}
          <a className="link" href={CLINIC.maps} target="_blank" rel="noreferrer">{t.actions.openMaps}</a>
        </p>
      </div>
    </>
  )
}
