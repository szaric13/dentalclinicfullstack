import { useState } from "react"
import toast from "react-hot-toast"
import { CLINIC } from "../../content/clinic.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { useAuth } from "../../lib/AuthContext.jsx"
import { errorText } from "../../lib/errors.js"
import { halfHours } from "../../lib/schedule.js"
import { adminApi, doctorApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import Notice from "../../components/Notice.jsx"
import AbsencePanel from "./AbsencePanel.jsx"
import { Panel, PanelHead } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./HoursPage.module.css"

const DAYS = ["Ponedeljak", "Utorak", "Sreda", "Četvrtak", "Petak", "Subota"]
const OFF = { works: false, startTime: "", endTime: "", breakStart: "", breakEnd: "" }
const SATURDAY = 6
/** When the clinic may be open at all; the server accepts nothing outside of it. */
const OPEN = { from: "08:00", until: "19:00", untilOnSaturday: "12:00" }

/** The hours written on the site, as a day of this form. */
function publishedHours(dayOfWeek) {
  const [startTime, endTime] = (dayOfWeek === SATURDAY ? CLINIC.hours.saturday : CLINIC.hours.weekdays).split("–")
  return { ...OFF, works: true, startTime, endTime }
}

export default function HoursPage() {
  const { isAdmin } = useAuth()
  const { timeOff, closures } = useStaffData()
  return (
    <>
      <PanelHead title="Radno vreme" text="Od ovoga zavisi koje termine pacijenti vide na sajtu." />
      <WeeklyHours />
      <AbsencePanel
        title="Moja odsustva"
        text="Tada niko ne može da zakaže kod Vas. Već zakazane termine prvo otkažite."
        items={timeOff}
        onAdd={doctorApi.addTimeOff}
        onRemove={doctorApi.removeTimeOff}
      />
      {isAdmin && (
        <AbsencePanel
          title="Neradni dani ordinacije"
          text="Praznici i dani kada ne radi nijedan doktor."
          items={closures}
          onAdd={adminApi.addClosure}
          onRemove={adminApi.removeClosure}
        />
      )}
    </>
  )
}

function WeeklyHours() {
  const language = useLanguage()
  const { workingHours, reload } = useStaffData()
  const saved = DAYS.map((_, i) => {
    const hours = workingHours.find((entry) => entry.dayOfWeek === i + 1)
    if (!hours) return OFF
    const time = (value) => value?.slice(0, 5) ?? ""
    return {
      works: true,
      startTime: time(hours.startTime),
      endTime: time(hours.endTime),
      breakStart: time(hours.breakStart),
      breakEnd: time(hours.breakEnd),
    }
  })
  // Only what the doctor has changed, so that a refresh of the panel does not undo it.
  const [changes, setChanges] = useState({})
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)

  const days = saved.map((day, i) => changes[i] ?? day)
  const same = (a, b) => Object.keys(OFF).every((key) => a[key] === b[key])
  const changed = days.map((day, i) => i).filter((i) => !same(days[i], saved[i]))
  const differsFromSite = days.some((day, i) => {
    const published = publishedHours(i + 1)
    return day.startTime !== published.startTime || day.endTime !== published.endTime
  })

  const change = (i, values) => {
    setChanges({ ...changes, [i]: { ...days[i], ...values } })
    setErrors({ ...errors, [i]: undefined })
  }

  const save = async (event) => {
    event.preventDefault()
    setBusy(true)
    const failed = {}
    const remaining = {}
    for (const i of changed) {
      const { works, startTime, endTime, breakStart, breakEnd } = days[i]
      try {
        if (works) {
          await doctorApi.saveWorkingHours({
            dayOfWeek: i + 1,
            startTime: startTime || null,
            endTime: endTime || null,
            breakStart: breakStart || null,
            breakEnd: breakEnd || null,
          })
        } else {
          await doctorApi.removeWorkingHours(i + 1)
        }
      } catch (error) {
        failed[i] = errorText(error, language)
        remaining[i] = days[i]
      }
    }
    await reload()
    setChanges(remaining)
    setErrors(failed)
    setBusy(false)
    if (Object.keys(failed).length === 0) toast.success("Radno vreme je sačuvano.")
  }

  return (
    <Panel title="Radna nedelja">
      {differsFromSite && (
        <div className={styles.differs}>
          <Notice kind="warning">
            <p>
              Na sajtu piše: ponedeljak–petak {CLINIC.hours.weekdays}, subota {CLINIC.hours.saturday}. Ovde je upisano
              drugačije, pa pacijenti mogu da zakažu van tog vremena.
            </p>
            <Button
              variant="soft"
              size="small"
              onClick={() => setChanges(Object.fromEntries(DAYS.map((_, i) => [i, publishedHours(i + 1)])))}
            >
              Preuzmite vreme sa sajta
            </Button>
          </Notice>
        </div>
      )}
      <form onSubmit={save}>
        <ul className={styles.days}>
          {DAYS.map((name, i) => (
            <li key={name}>
              <label className={styles.works}>
                <input
                  type="checkbox"
                  checked={days[i].works}
                  onChange={(event) => change(i, event.target.checked ? publishedHours(i + 1) : OFF)}
                />
                {name}
              </label>
              {days[i].works ? (
                <div className={styles.times}>
                  <Period label="Radi" dayIndex={i} value={days[i]} from="startTime" until="endTime" onChange={change} />
                  <Period label="Pauza" dayIndex={i} value={days[i]} from="breakStart" until="breakEnd" onChange={change} optional />
                </div>
              ) : (
                <p className="soft">Ne radi</p>
              )}
              {errors[i] && <p className={styles.error} role="alert">{errors[i]}</p>}
            </li>
          ))}
        </ul>
        <Button type="submit" busy={busy} disabled={changed.length === 0}>Sačuvajte radno vreme</Button>
      </form>
    </Panel>
  )
}

function Period({ label, dayIndex, value, from, until, onChange, optional }) {
  const closing = dayIndex + 1 === SATURDAY ? OPEN.untilOnSaturday : OPEN.until
  const select = (field, word) => {
    // A time that is not on the half hour stays in the list, or saving would change it silently.
    const times = [...new Set([...halfHours(OPEN.from, closing), value[field]])].filter(Boolean).sort()
    return (
      <select
        className="numbers"
        value={value[field]}
        onChange={(event) => onChange(dayIndex, { [field]: event.target.value })}
        aria-label={`${DAYS[dayIndex]}, ${label.toLowerCase()} ${word}`}
      >
        {(optional || !value[field]) && <option value="">–</option>}
        {times.map((time) => <option key={time}>{time}</option>)}
      </select>
    )
  }
  return (
    <div className={styles.period}>
      <span aria-hidden="true">{label}</span>
      {select(from, "od")}
      <span aria-hidden="true">–</span>
      {select(until, "do")}
    </div>
  )
}
