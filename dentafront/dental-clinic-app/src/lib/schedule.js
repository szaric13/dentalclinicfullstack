import { clinicNow, dayKey, timeOf, weekday } from "./dates.js"

/** The grid on which the server lets appointments start, counted from the beginning of a shift. */
const STEP_MINUTES = 30

export const isActive = (appointment) => ["SCHEDULED", "CONFIRMED"].includes(appointment.status)
/** Cancelled appointments leave their time free; a missed one did take it. */
export const takesTime = (appointment) => appointment.status !== "CANCELLED"

const minutesOf = (time) => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5))
const timeFrom = (minutes) =>
  `${String(Math.floor(minutes / 60)).padStart(2, "0")}:${String(minutes % 60).padStart(2, "0")}`

/**
 * Times at which an appointment could begin. The server checks again; this only avoids offering what it would refuse.
 *
 * @param hours the doctor's working hours of all days, as the API returns them
 * @param busy  appointments and absences: anything with a start and an end
 * @param now   the clock of the clinic
 */
export function freeStarts(day, hours, busy, durationMinutes, now = clinicNow()) {
  const today = hours.find((entry) => entry.dayOfWeek === weekday(day))
  if (!today || day < dayKey(now)) return []
  const taken = busy.map((period) => [
    dayKey(period.start) < day ? 0 : dayKey(period.start) > day ? Infinity : minutesOf(timeOf(period.start)),
    dayKey(period.end) > day ? Infinity : dayKey(period.end) < day ? 0 : minutesOf(timeOf(period.end)),
  ])
  const shifts = today.breakStart
    ? [[today.startTime, today.breakStart], [today.breakEnd, today.endTime]]
    : [[today.startTime, today.endTime]]
  const notBefore = day === dayKey(now) ? now.getHours() * 60 + now.getMinutes() : -1

  const starts = []
  for (const [from, to] of shifts) {
    for (let start = minutesOf(from); start + durationMinutes <= minutesOf(to); start += STEP_MINUTES) {
      const free = taken.every(([begin, end]) => end <= start || begin >= start + durationMinutes)
      if (free && start > notBefore) starts.push(timeFrom(start))
    }
  }
  return starts
}

/** Every half hour from one time to another, both included, for lists in which a time is chosen. */
export function halfHours(from, to) {
  const times = []
  for (let time = minutesOf(from); time <= minutesOf(to); time += STEP_MINUTES) times.push(timeFrom(time))
  return times
}

/** Free time of a day as pairs of times, for example ["10:00", "12:00"]. */
export function freePeriods(day, hours, busy, now) {
  const periods = []
  for (const start of freeStarts(day, hours, busy, STEP_MINUTES, now)) {
    const end = timeFrom(minutesOf(start) + STEP_MINUTES)
    const last = periods.at(-1)
    if (last?.[1] === start) last[1] = end
    else periods.push([start, end])
  }
  return periods
}

/** The patients of these appointments, each once; for filling in the form of a new appointment. */
export function patientsOf(appointments) {
  const patients = new Map()
  for (const { patientPhone, patientName } of appointments) {
    if (patientPhone && !patients.has(patientPhone)) patients.set(patientPhone, { phone: patientPhone, name: patientName })
  }
  return [...patients.values()]
}
