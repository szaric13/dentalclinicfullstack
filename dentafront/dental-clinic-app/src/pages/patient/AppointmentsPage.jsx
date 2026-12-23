import { useState } from "react"
import { CLINIC } from "../../content/clinic.js"
import { useLoad } from "../../hooks/useLoad.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { useAuth } from "../../lib/AuthContext.jsx"
import { downloadCalendarFile } from "../../lib/calendar.js"
import { capitalize, clinicNow, dayOf, formatDate, formatDay, hoursUntil, monthName, dayKey, timeOf } from "../../lib/dates.js"
import { fill, fullName } from "../../lib/format.js"
import { patientApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import ChangePassword from "../../components/ChangePassword.jsx"
import { LoadError, Loading } from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import StatusBadge from "../../components/StatusBadge.jsx"
import { CancelDialog, RescheduleDialog, ReviewDialog } from "./AppointmentDialogs.jsx"
import styles from "./AppointmentsPage.module.css"

/** How long before an appointment the patient may still change it; the server decides, this only hides buttons. */
const NOTICE_HOURS = 24

const isActive = (appointment) => ["SCHEDULED", "CONFIRMED"].includes(appointment.status)

export default function AppointmentsPage() {
  const { t, to } = useLanguage()
  const profile = useLoad(patientApi.profile)
  const appointments = useLoad(async () => {
    const [all, reviewed] = await Promise.all([patientApi.appointments(), patientApi.reviewedAppointments()])
    return all.map((appointment) => ({ ...appointment, reviewed: reviewed.includes(appointment.id) }))
  })
  const [dialog, setDialog] = useState(null)

  const now = clinicNow()
  const upcoming = (appointments.data || [])
    .filter((appointment) => isActive(appointment) && new Date(appointment.end) > now)
    .sort((a, b) => a.start.localeCompare(b.start))
  const past = (appointments.data || []).filter((appointment) => !upcoming.includes(appointment))
  const [next, ...later] = upcoming

  const open = (kind, appointment) => setDialog({ kind, appointment })
  const close = () => setDialog(null)
  const changed = () => {
    close()
    appointments.reload()
  }

  return (
    <Page title={t.patient.appointments.title} route="appointments" noindex>
      <div className="wrap page">
        <div className={styles.head}>
          <div>
            <h1 className="title-long">{t.patient.appointments.title}</h1>
            {profile.data && <p className={styles.greeting}>{t.patient.appointments.greeting(profile.data.firstName)}</p>}
          </div>
          {(next || past.length > 0) && <Button to={to("book")}>{t.actions.book}</Button>}
        </div>

        {appointments.loading && !appointments.data && <Loading />}
        {appointments.error && <LoadError message={t.patient.appointments.loadFailed} onRetry={appointments.reload} />}
        {appointments.data?.length === 0 && (
          <div className={`surface ${styles.empty}`}>
            <h2 className="h3">{t.patient.appointments.emptyTitle}</h2>
            <p>{t.patient.appointments.emptyText}</p>
            <Button to={to("book")}>{t.actions.book}</Button>
          </div>
        )}

        {next && <NextAppointment appointment={next} onOpen={open} />}
        <AppointmentList title={t.patient.appointments.upcoming} appointments={later} onOpen={open} />
        <AppointmentList title={t.patient.appointments.past} appointments={past} onOpen={open} />
        {profile.data && <Account profile={profile.data} />}
      </div>

      {dialog?.kind === "cancel" && <CancelDialog appointment={dialog.appointment} onClose={close} onDone={changed} />}
      {dialog?.kind === "reschedule" && <RescheduleDialog appointment={dialog.appointment} onClose={close} onDone={changed} />}
      {dialog?.kind === "review" && <ReviewDialog appointment={dialog.appointment} onClose={close} onDone={changed} />}
    </Page>
  )
}

function NextAppointment({ appointment, onOpen }) {
  const { lang, t } = useLanguage()
  const day = dayKey(appointment.start)
  return (
    <section className={`surface ${styles.next}`} aria-labelledby="next">
      <p className={styles.date} aria-hidden="true">
        <b className="numbers">{dayOf(day).getDate()}</b>
        <span>{monthName(day, lang)}</span>
      </p>
      <div className={styles.nextBody}>
        <h2 id="next" className={styles.nextLabel}>{t.patient.appointments.next}</h2>
        <p className={styles.nextTime}>
          {capitalize(formatDay(day, lang))}
          <span className="numbers">{timeOf(appointment.start)}–{timeOf(appointment.end)}</span>
        </p>
        <p>{appointment.serviceName}, {t.patient.appointments.withDoctor(`dr ${appointment.doctorName}`)}</p>
        <p className={styles.status}>
          <StatusBadge status={appointment.status} />
          {appointment.status === "SCHEDULED" && <span>{t.patient.appointments.waiting}</span>}
        </p>
        <Actions appointment={appointment} onOpen={onOpen} />
      </div>
    </section>
  )
}

function AppointmentList({ title, appointments, onOpen }) {
  const { lang, t } = useLanguage()
  if (appointments.length === 0) return null
  return (
    <section className={styles.section}>
      <h2 className="h3">{title}</h2>
      <ul>
        {appointments.map((appointment) => (
          <li key={appointment.id} className={styles.item}>
            <p className={styles.itemDate}>
              {formatDate(appointment.start, lang)}
              <span className="numbers">{timeOf(appointment.start)}</span>
            </p>
            <div>
              <h3>{appointment.serviceName}</h3>
              <p className="soft">{t.patient.appointments.withDoctor(`dr ${appointment.doctorName}`)}</p>
              {appointment.cancellationReason && (
                <p className="soft">{t.patient.appointments.reason} {appointment.cancellationReason}</p>
              )}
              <Actions appointment={appointment} onOpen={onOpen} />
            </div>
            <StatusBadge status={appointment.status} />
          </li>
        ))}
      </ul>
    </section>
  )
}

function Actions({ appointment, onOpen }) {
  const { t } = useLanguage()
  if (appointment.status === "COMPLETED" && !appointment.reviewed) {
    return (
      <div className={styles.actions}>
        <Button variant="soft" size="small" onClick={() => onOpen("review", appointment)}>{t.patient.appointments.review}</Button>
      </div>
    )
  }
  const hours = hoursUntil(appointment.start)
  if (!isActive(appointment) || hours <= 0) return null
  return (
    <>
      <div className={styles.actions}>
        {hours >= NOTICE_HOURS && (
          <>
            <Button variant="soft" size="small" onClick={() => onOpen("reschedule", appointment)}>{t.patient.appointments.reschedule}</Button>
            <Button variant="danger" size="small" onClick={() => onOpen("cancel", appointment)}>{t.patient.appointments.cancel}</Button>
          </>
        )}
        <Button variant="soft" size="small" onClick={() => downloadCalendarFile(appointment)}>{t.patient.appointments.calendar}</Button>
      </div>
      {hours < NOTICE_HOURS && (
        <p className={styles.tooLate}>
          {fill(t.patient.appointments.tooLate, {
            phone: <a key="phone" className="link numbers" href={CLINIC.phoneHref}>{CLINIC.phone}</a>,
          })}
        </p>
      )}
    </>
  )
}

function Account({ profile }) {
  const { lang, t, to } = useLanguage()
  const { signOut } = useAuth()
  const [changing, setChanging] = useState(false)
  return (
    <section className={`${styles.section} ${styles.account}`}>
      <h2 className="h3">{t.patient.account.title}</h2>
      <dl>
        <div><dt>{t.patient.account.name}</dt><dd>{fullName(profile)}</dd></div>
        <div><dt>{t.common.phone}</dt><dd className="numbers">{profile.phone}</dd></div>
        {profile.email && <div><dt>{t.common.email}</dt><dd>{profile.email}</dd></div>}
        {profile.dateOfBirth && (
          <div><dt>{t.patient.account.birthDate}</dt><dd>{formatDate(profile.dateOfBirth, lang)}</dd></div>
        )}
      </dl>
      <div className={styles.actions}>
        <Button variant="soft" size="small" onClick={() => setChanging(true)}>{t.patient.account.changePassword}</Button>
        <Button variant="soft" size="small" onClick={() => signOut(to("home"))}>{t.patient.account.logout}</Button>
      </div>
      {changing && <ChangePassword save={patientApi.changePassword} loginPath={to("login")} onClose={() => setChanging(false)} />}
    </section>
  )
}
