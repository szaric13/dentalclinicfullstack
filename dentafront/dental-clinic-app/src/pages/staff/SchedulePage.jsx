import { useState } from "react"
import { Link, useSearchParams } from "react-router-dom"
import {
  addDays, capitalize, clinicNow, dayKey, dayName, dayOf, formatDay, formatMoment, formatShortDay, mondayOf,
  monthName, shortDayName, timeOf, weekday,
} from "../../lib/dates.js"
import { plural } from "../../lib/plural.js"
import { freePeriods, takesTime } from "../../lib/schedule.js"
import Arrow from "../../components/Arrow.jsx"
import Button from "../../components/Button.jsx"
import Segmented from "../../components/Segmented.jsx"
import StatusBadge from "../../components/StatusBadge.jsx"
import AppointmentDialog from "./AppointmentDialog.jsx"
import { Empty, Panel, PanelHead } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./SchedulePage.module.css"

const VIEWS = [["day", "Dan"], ["week", "Nedelja"], ["month", "Mesec"]]
const WORKING_DAYS = [0, 1, 2, 3, 4, 5]
const count = (n) => plural(n, "termin", "termina", "termina")

/** Moves a day by whole months and stays in the month even if it is shorter. */
function addMonths(key, months) {
  const date = dayOf(`${key.slice(0, 7)}-01`)
  date.setMonth(date.getMonth() + months)
  return dayKey(date)
}

export default function SchedulePage() {
  const { appointments } = useStaffData()
  const [params, setParams] = useSearchParams()
  const [openId, setOpenId] = useState(null)
  const today = dayKey(clinicNow())
  const view = params.get("view") || "day"
  const day = params.get("date") || today
  const show = (nextView, nextDay) => setParams({ view: nextView, date: nextDay }, { preventScrollReset: true })

  const move = (direction) => {
    if (view === "day") return show(view, addDays(day, direction))
    if (view === "week") return show(view, addDays(day, 7 * direction))
    return show(view, addMonths(day, direction))
  }
  const sorted = [...appointments].sort((a, b) => a.start.localeCompare(b.start))
  const now = clinicNow()
  const waiting = sorted.filter(({ status, start }) => status === "SCHEDULED" && new Date(start) > now)

  return (
    <>
      <PanelHead title="Raspored">
        <div className={styles.views}>
          <Segmented label="Prikaz" options={VIEWS} value={view} onChange={(next) => show(next, day)} />
        </div>
      </PanelHead>

      <div className={styles.columns}>
        <div>
          <div className={styles.stepper}>
            <button type="button" onClick={() => move(-1)} aria-label="Ranije"><Arrow to="left" /></button>
            <h2 aria-live="polite">{periodTitle(view, day)}</h2>
            <button type="button" onClick={() => move(1)} aria-label="Kasnije"><Arrow /></button>
            {day !== today && <Button variant="soft" size="small" onClick={() => show(view, today)}>Danas</Button>}
          </div>
          {view === "day" && <Day day={day} appointments={sorted} onOpen={setOpenId} />}
          {view === "week" && <Week day={day} appointments={sorted} onOpen={setOpenId} onDay={(next) => show("day", next)} />}
          {view === "month" && <Month day={day} appointments={sorted} onDay={(next) => show("day", next)} />}
        </div>

        <aside>
          <Panel title="Čeka potvrdu">
            {waiting.length === 0 ? (
              <Empty>Svi zahtevi su potvrđeni.</Empty>
            ) : (
              <ul className={styles.waiting}>
                {waiting.map((appointment) => (
                  <li key={appointment.id}>
                    <button type="button" onClick={() => setOpenId(appointment.id)}>
                      <b>{capitalize(formatMoment(appointment.start))}</b>
                      <span>{appointment.patientName}, {appointment.serviceName}</span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </aside>
      </div>

      {openId && (
        <AppointmentDialog
          appointment={appointments.find((appointment) => appointment.id === openId)}
          onClose={() => setOpenId(null)}
        />
      )}
    </>
  )
}

function periodTitle(view, day) {
  if (view === "day") return capitalize(formatDay(day))
  if (view === "month") return `${capitalize(monthName(day))} ${day.slice(0, 4)}.`
  const monday = mondayOf(day)
  return `${formatShortDay(monday)} – ${formatShortDay(addDays(monday, 5))} ${monday.slice(0, 4)}.`
}

/** Appointments and the free time between them, in one line of time. */
function Day({ day, appointments, onOpen }) {
  const { workingHours, timeOff, closures } = useStaffData()
  const ofDay = appointments.filter((appointment) => dayKey(appointment.start) === day)
  const absences = [...timeOff, ...closures].filter(
    (absence) => absence.start < `${addDays(day, 1)}T00:00` && absence.end > `${day}T00:00:00`
  )
  const free = freePeriods(day, workingHours, [...ofDay.filter(takesTime), ...absences])
  const works = workingHours.some((hours) => hours.dayOfWeek === weekday(day))
  const lines = [
    ...ofDay.map((appointment) => ({ at: timeOf(appointment.start), appointment })),
    ...free.map(([from, to]) => ({ at: from, to })),
  ].sort((a, b) => a.at.localeCompare(b.at))

  return (
    <>
      {absences.map((absence) => (
        <p key={absence.id} className={styles.absence}>
          Odsustvo {formatMoment(absence.start)} – {formatMoment(absence.end)}{absence.reason && `: ${absence.reason}`}
        </p>
      ))}
      {!works && <p className={styles.absence}>Ordinacija tog dana ne radi.</p>}
      <ul className={styles.agenda}>
        {lines.map(({ at, to, appointment }) =>
          appointment ? (
            <li key={appointment.id} className={`${styles.item} ${styles[appointment.status]}`}>
              <p className={`${styles.time} numbers`}>{at}<small>{timeOf(appointment.end)}</small></p>
              <div>
                <button type="button" className={styles.patient} onClick={() => onOpen(appointment.id)}>
                  {appointment.patientName}
                </button>
                <p>{appointment.serviceName}</p>
                {appointment.patientNotes && <p className={styles.note}>{appointment.patientNotes}</p>}
              </div>
              <StatusBadge status={appointment.status} />
            </li>
          ) : (
            <li key={at}>
              <Link className={styles.free} to={`/doctor/new?date=${day}&time=${at}`}>
                <span><b className="numbers">{at}–{to}</b> slobodno</span>
                <span>Zakažite</span>
              </Link>
            </li>
          )
        )}
      </ul>
      {works && lines.length === 0 && absences.length === 0 && <Empty>Tog dana nema termina.</Empty>}
    </>
  )
}

function Week({ day, appointments, onOpen, onDay }) {
  const today = dayKey(clinicNow())
  const monday = mondayOf(day)
  return (
    <div className={styles.week}>
      {WORKING_DAYS.map((offset) => {
        const key = addDays(monday, offset)
        const ofDay = appointments.filter((appointment) => dayKey(appointment.start) === key && takesTime(appointment))
        return (
          <section key={key} className={key === today ? styles.today : ""}>
            <button type="button" className={styles.weekday} onClick={() => onDay(key)}>
              <span>{shortDayName(key)}</span> {formatShortDay(key)}
            </button>
            {ofDay.length === 0 && <p className={styles.nothing}>Nema termina</p>}
            {ofDay.map((appointment) => (
              <button
                key={appointment.id}
                type="button"
                className={`${styles.line} ${styles[appointment.status]}`}
                onClick={() => onOpen(appointment.id)}
              >
                <b className="numbers">{timeOf(appointment.start)}</b> {appointment.patientName}
              </button>
            ))}
          </section>
        )
      })}
    </div>
  )
}

function Month({ day, appointments, onDay }) {
  const today = dayKey(clinicNow())
  const month = day.slice(0, 7)
  const counts = {}
  appointments.filter(takesTime).forEach(({ start }) => (counts[dayKey(start)] = (counts[dayKey(start)] || 0) + 1))
  const first = mondayOf(`${month}-01`)
  const last = addDays(addMonths(day, 1), -1)
  const days = []
  for (let key = first; key <= last || weekday(key) !== 1; key = addDays(key, 1)) days.push(key)

  return (
    <div className={styles.month}>
      {days.slice(0, 7).map((key) => <span key={key} className={styles.monthHead}>{shortDayName(key)}</span>)}
      {days.map((key) =>
        key.startsWith(month) ? (
          <button key={key} type="button" className={key === today ? styles.today : ""} onClick={() => onDay(key)}>
            <b className="numbers">{dayOf(key).getDate()}<span className="sr-only">. {monthName(key)}, {dayName(key)}</span></b>
            {counts[key] && (
              <span className={`${styles.count} numbers`}>
                {counts[key]}<span className="sr-only"> {count(counts[key]).split(" ")[1]}</span>
              </span>
            )}
          </button>
        ) : (
          <span key={key} />
        )
      )}
    </div>
  )
}
