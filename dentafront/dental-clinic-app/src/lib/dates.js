import { CLINIC } from "../content/clinic.js"

/**
 * Appointment times are the clock on the clinic's wall, without an offset ("2026-12-29T09:00:00"). They are parsed
 * as if they were local, which shows the same clock everywhere; only "now" has to be converted to the clinic.
 */
export function clinicNow() {
  return new Date(new Date().toLocaleString("en-US", { timeZone: CLINIC.timeZone }))
}

const two = (n) => String(n).padStart(2, "0")

/** The calendar day of a date or of a wall-clock time: "2026-12-29". */
export function dayKey(value) {
  if (typeof value === "string") return value.slice(0, 10)
  return `${value.getFullYear()}-${two(value.getMonth() + 1)}-${two(value.getDate())}`
}

export function timeOf(value) {
  return value.slice(11, 16)
}

/** Noon, so that no change of the clock can move it to another day. */
export function dayOf(key) {
  return new Date(`${key}T12:00:00`)
}

export function addDays(key, days) {
  const date = dayOf(key)
  date.setDate(date.getDate() + days)
  return dayKey(date)
}

/** 1 is Monday, 7 is Sunday. */
export function weekday(key) {
  return dayOf(key).getDay() || 7
}

export function mondayOf(key) {
  return addDays(key, 1 - weekday(key))
}

export function hoursUntil(wallClock) {
  return (new Date(wallClock) - clinicNow()) / 3_600_000
}

const SR = {
  months: ["januar", "februar", "mart", "april", "maj", "jun", "jul", "avgust", "septembar", "oktobar", "novembar",
    "decembar"],
  shortMonths: ["jan", "feb", "mar", "apr", "maj", "jun", "jul", "avg", "sep", "okt", "nov", "dec"],
  days: ["ponedeljak", "utorak", "sreda", "četvrtak", "petak", "subota", "nedelja"],
  shortDays: ["pon", "uto", "sre", "čet", "pet", "sub", "ned"],
}
const EN = {
  months: ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October",
    "November", "December"],
  shortMonths: ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"],
  days: ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"],
  shortDays: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"],
}
const names = (lang) => (lang === "en" ? EN : SR)

export const dayName = (key, lang) => names(lang).days[weekday(key) - 1]
export const shortDayName = (key, lang) => names(lang).shortDays[weekday(key) - 1]
export const monthName = (key, lang) => names(lang).months[dayOf(key).getMonth()]

/** "29. decembar 2026." or "29 December 2026" */
export function formatDate(value, lang) {
  const key = dayKey(value)
  const date = dayOf(key)
  const month = monthName(key, lang)
  return lang === "en"
    ? `${date.getDate()} ${month} ${date.getFullYear()}`
    : `${date.getDate()}. ${month} ${date.getFullYear()}.`
}

/** "utorak, 29. decembar" or "Tuesday, 29 December" */
export function formatDay(value, lang) {
  const key = dayKey(value)
  const day = dayOf(key).getDate()
  return lang === "en" ? `${dayName(key, lang)}, ${day} ${monthName(key, lang)}`
    : `${dayName(key, lang)}, ${day}. ${monthName(key, lang)}`
}

/** "29. dec" or "29 Dec" */
export function formatShortDay(value, lang) {
  const date = dayOf(dayKey(value))
  const month = names(lang).shortMonths[date.getMonth()]
  return lang === "en" ? `${date.getDate()} ${month}` : `${date.getDate()}. ${month}`
}

/** "utorak, 29. decembar u 09:00" or "Tuesday, 29 December at 09:00" */
export function formatMoment(wallClock, lang) {
  return `${formatDay(wallClock, lang)} ${lang === "en" ? "at" : "u"} ${timeOf(wallClock)}`
}

/** A moment recorded by the server in UTC, shown on the clinic's clock. */
export function formatInstant(instant) {
  const local = new Date(instant).toLocaleString("sv-SE", { timeZone: CLINIC.timeZone })
  return `${formatDate(local.slice(0, 10))} ${local.slice(11, 16)}`
}

export function capitalize(text) {
  return text.charAt(0).toUpperCase() + text.slice(1)
}
