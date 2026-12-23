import assert from "node:assert/strict"
import { test } from "node:test"
import { calendarFile } from "../src/lib/calendar.js"
import { areaKeyOf } from "../src/lib/areas.js"
import { errorText } from "../src/lib/errors.js"
import { fill, formatDuration, formatPrice, formatRating } from "../src/lib/format.js"
import { plural } from "../src/lib/plural.js"
import { digitsOf, isPhone } from "../src/lib/validation.js"
import en from "../src/i18n/en.js"
import sr from "../src/i18n/sr.js"
import { languageOf, pathTo } from "../src/i18n/routes.js"

test("phone numbers are accepted however people write them", () => {
  for (const written of ["064 123 4567", "064/123-4567", "+381 64 123 4567", "00381641234567"]) {
    assert.equal(digitsOf(written), "0641234567")
  }
  assert.equal(isPhone("12345"), false)
})

test("Serbian plurals", () => {
  const appointments = [1, 2, 5, 11, 12, 21, 22, 112].map((n) => plural(n, "termin", "termina", "termina*"))
  assert.deepEqual(appointments, ["1 termin", "2 termina", "5 termina*", "11 termina*", "12 termina*", "21 termin",
    "22 termina", "112 termina*"])
})

test("prices and durations", () => {
  assert.equal(formatPrice(15000), "15.000 RSD")
  assert.equal(formatPrice(null), null)
  assert.equal(formatDuration(90), "1 h 30 min")
  assert.equal(formatRating(4.75, "sr"), "4,8")
})

test("placeholders are replaced by elements", () => {
  assert.deepEqual(fill("Pozovite {phone}.", { phone: 1 }), ["Pozovite ", 1, "."])
})

test("the calendar file states the clinic's time zone and escapes text", () => {
  const file = calendarFile({ id: 7, serviceName: "Pregled; kontrola", start: "2026-12-29T09:00:00", end: "2026-12-29T09:30:00" })
  assert.match(file, /DTSTART;TZID=Europe\/Belgrade:20261229T090000\r\n/)
  assert.match(file, /SUMMARY:Pregled\\; kontrola\\, /)
})

test("services find their area by specialization", () => {
  assert.equal(areaKeyOf({ specialization: "Protetika" }), "prosthodontics")
  assert.equal(areaKeyOf({ specialization: "Ortodoncija" }), undefined)
  assert.equal(areaKeyOf({}), undefined)
})

test("errors speak the language of the page", () => {
  const error = { response: { status: 409, data: { code: "SLOT_UNAVAILABLE", detail: "Termin je zauzet." } } }
  assert.equal(errorText(error, { lang: "sr", t: sr }), "Termin je zauzet.")
  assert.equal(errorText(error, { lang: "en", t: en }), en.errors.codes.SLOT_UNAVAILABLE)
  assert.equal(errorText(new Error("timeout"), { lang: "en", t: en }), en.errors.network)
})

test("addresses decide the language", () => {
  assert.equal(languageOf("/en/services"), "en")
  assert.equal(languageOf("/endodoncija"), "sr")
  assert.equal(pathTo("en", "area", "endodontics"), "/en/services/endodontics")
})

test("both languages have the same texts", () => {
  const shape = (value, path = "") => {
    if (typeof value === "function") return [`${path}()`]
    if (Array.isArray(value)) return value.flatMap((item, i) => shape(item, `${path}.${i}`))
    if (typeof value === "object") return Object.keys(value).sort().flatMap((key) => shape(value[key], `${path}.${key}`))
    return [path]
  }
  const { codes: _, ...errors } = en.errors
  assert.deepEqual(shape({ ...en, errors }), shape(sr))
})
