import { useEffect, useState } from "react"
import { CLINIC } from "../content/clinic.js"
import { useLoad } from "../hooks/useLoad.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import {
  addDays, capitalize, clinicNow, dayKey, dayName, dayOf, formatDay, formatShortDay, mondayOf, shortDayName, timeOf,
  weekday,
} from "../lib/dates.js"
import { fill } from "../lib/format.js"
import { patientApi } from "../lib/services.js"
import Arrow from "./Arrow.jsx"
import { LoadError, Loading } from "./Notice.jsx"
import styles from "./SlotPicker.module.css"

const SUNDAY = 7

/** The first day with free times from today on, with those times. */
async function firstFreeDay(doctorId, serviceId, today) {
  const slots = await patientApi.availableSlots(doctorId, serviceId, today)
  if (slots.length > 0) return { day: today, slots, alternatives: [] }
  const alternatives = await patientApi.alternativeDates(doctorId, serviceId, today)
  if (alternatives.length === 0) return { day: today, slots, alternatives }
  const day = dayKey(alternatives[0])
  return { day, slots: await patientApi.availableSlots(doctorId, serviceId, day), alternatives: [] }
}

async function freeTimes(doctorId, serviceId, day) {
  const slots = await patientApi.availableSlots(doctorId, serviceId, day)
  const alternatives = slots.length ? [] : await patientApi.alternativeDates(doctorId, serviceId, day)
  return { day, slots, alternatives: alternatives.map(dayKey) }
}

/**
 * Choice of a day and a free time. Opens on the first day that has any.
 *
 * @param value   the chosen start time or null
 * @param refresh change it to load the times again, for example after somebody else took one
 */
export default function SlotPicker({ doctorId, serviceId, value, onChange, refresh }) {
  const { lang, t } = useLanguage()
  const today = dayKey(clinicNow())
  const [chosenDay, setChosenDay] = useState(null)
  const { data, error, loading, reload } = useLoad(
    () => (chosenDay ? freeTimes(doctorId, serviceId, chosenDay) : firstFreeDay(doctorId, serviceId, today)),
    [doctorId, serviceId, chosenDay, refresh]
  )
  const day = chosenDay ?? data?.day ?? today
  const [monday, setMonday] = useState(mondayOf(today))

  // The week in view follows the day, also when the first free one is found in a later week.
  useEffect(() => setMonday(mondayOf(day)), [day])

  const choose = (next) => {
    setChosenDay(next)
    onChange(null)
  }

  const slots = loading ? null : data?.slots
  return (
    <div className={styles.picker}>
      <div className={styles.week}>
        <button
          type="button"
          className={styles.step}
          onClick={() => setMonday(addDays(monday, -7))}
          disabled={monday <= mondayOf(today)}
          aria-label={t.patient.slots.previousWeek}
        >
          <Arrow to="left" />
        </button>
        <fieldset className={styles.days}>
          <legend className="sr-only">{t.patient.slots.day}</legend>
          {[0, 1, 2, 3, 4, 5].map((offset) => {
            const key = addDays(monday, offset)
            return (
              <label key={key}>
                <input
                  type="radio"
                  name="day"
                  checked={key === day}
                  disabled={key < today || weekday(key) === SUNDAY}
                  onChange={() => choose(key)}
                  aria-label={formatDay(key, lang)}
                />
                <span aria-hidden="true">
                  <small>{shortDayName(key, lang)}</small>
                  <b className="numbers">{dayOf(key).getDate()}</b>
                </span>
              </label>
            )
          })}
        </fieldset>
        <button
          type="button"
          className={styles.step}
          onClick={() => setMonday(addDays(monday, 7))}
          aria-label={t.patient.slots.nextWeek}
        >
          <Arrow />
        </button>
      </div>

      <div className={styles.times} aria-live="polite">
        <p className={styles.dayTitle}>
          {capitalize(dayName(day, lang))}, {formatShortDay(day, lang)}
          {slots?.length > 0 && <span> · {t.patient.slots.free(slots.length)}</span>}
        </p>
        {loading && <Loading />}
        {error && <LoadError message={t.patient.slots.failed} onRetry={reload} />}
        {slots?.length > 0 && <Times slots={slots} value={value} onChange={onChange} />}
        {slots?.length === 0 && <NoTimes alternatives={data.alternatives} onChoose={choose} />}
      </div>
    </div>
  )
}

function Times({ slots, value, onChange }) {
  const { t } = useLanguage()
  const parts = [
    [t.patient.slots.morning, slots.filter((slot) => timeOf(slot) < "12:00")],
    [t.patient.slots.afternoon, slots.filter((slot) => timeOf(slot) >= "12:00")],
  ].filter(([, times]) => times.length > 0)
  return parts.map(([name, times]) => (
    <fieldset key={name} className={styles.part}>
      <legend>{name}</legend>
      <div>
        {times.map((slot) => (
          <label key={slot}>
            <input type="radio" name="time" checked={slot === value} onChange={() => onChange(slot)} />
            <span className="numbers">{timeOf(slot)}</span>
          </label>
        ))}
      </div>
    </fieldset>
  ))
}

function NoTimes({ alternatives, onChoose }) {
  const { lang, t } = useLanguage()
  if (alternatives.length === 0) {
    const phone = <a key="phone" className="link numbers" href={CLINIC.phoneHref}>{CLINIC.phone}</a>
    return <p>{t.patient.slots.none} {fill(t.patient.slots.noneSoon, { phone })}</p>
  }
  return (
    <div className={styles.alternatives}>
      <p>{t.patient.slots.none} {t.patient.slots.alternatives}</p>
      <div>
        {alternatives.map((day) => (
          <button key={day} type="button" onClick={() => onChoose(day)}>{formatDay(day, lang)}</button>
        ))}
      </div>
    </div>
  )
}
