import { CLINIC } from "../content/clinic.js"

/** Serbia's clock changes, needed by calendars that do not know the zone by name. */
const TIME_ZONE = `BEGIN:VTIMEZONE
TZID:Europe/Belgrade
BEGIN:DAYLIGHT
TZOFFSETFROM:+0100
TZOFFSETTO:+0200
DTSTART:19700329T020000
RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=-1SU
END:DAYLIGHT
BEGIN:STANDARD
TZOFFSETFROM:+0200
TZOFFSETTO:+0100
DTSTART:19701025T030000
RRULE:FREQ=YEARLY;BYMONTH=10;BYDAY=-1SU
END:STANDARD
END:VTIMEZONE`

const compact = (wallClock) => wallClock.slice(0, 19).replace(/[-:]/g, "")
const escape = (text) => text.replace(/([\\;,])/g, "\\$1").replace(/\n/g, "\\n")

/** An iCalendar file with one appointment, in the clinic's time zone wherever it is opened. */
export function calendarFile(appointment, now = new Date()) {
  return `BEGIN:VCALENDAR
VERSION:2.0
PRODID:-//dr Zaric//Termini//SR
${TIME_ZONE}
BEGIN:VEVENT
UID:termin-${appointment.id}@drzaric.rs
DTSTAMP:${now.toISOString().slice(0, 19).replace(/[-:]/g, "")}Z
DTSTART;TZID=Europe/Belgrade:${compact(appointment.start)}
DTEND;TZID=Europe/Belgrade:${compact(appointment.end)}
SUMMARY:${escape(`${appointment.serviceName}, ${CLINIC.name}`)}
LOCATION:${escape(`${CLINIC.street}, ${CLINIC.city}`)}
DESCRIPTION:${escape(CLINIC.phone)}
END:VEVENT
END:VCALENDAR
`.replace(/\n/g, "\r\n")
}

export function downloadCalendarFile(appointment) {
  const url = URL.createObjectURL(new Blob([calendarFile(appointment)], { type: "text/calendar;charset=utf-8" }))
  const link = document.createElement("a")
  link.href = url
  link.download = `termin-${appointment.start.slice(0, 10)}.ics`
  link.click()
  URL.revokeObjectURL(url)
}
