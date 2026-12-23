import assert from "node:assert/strict"
import { test } from "node:test"
import { addDays, formatDay, formatInstant, formatMoment, mondayOf, weekday } from "../src/lib/dates.js"

test("days follow the calendar across months, years and clock changes", () => {
  assert.equal(addDays("2026-12-31", 1), "2027-01-01")
  assert.equal(addDays("2026-03-28", 1), "2026-03-29")
  assert.equal(addDays("2026-10-25", -1), "2026-10-24")
  assert.equal(weekday("2026-12-27"), 7)
  assert.equal(mondayOf("2026-12-27"), "2026-12-21")
  assert.equal(mondayOf("2026-12-21"), "2026-12-21")
})

test("dates are written the way each language writes them", () => {
  assert.equal(formatMoment("2026-12-29T09:00:00", "sr"), "utorak, 29. decembar u 09:00")
  assert.equal(formatMoment("2026-12-29T09:00:00", "en"), "Tuesday, 29 December at 09:00")
  assert.equal(formatDay("2026-08-01", "sr"), "subota, 1. avgust")
})

test("moments recorded in UTC are shown on the clinic's clock", () => {
  assert.equal(formatInstant("2026-12-31T23:30:00Z"), "1. januar 2027. 00:30")
  assert.equal(formatInstant("2026-07-01T10:00:00Z"), "1. jul 2026. 12:00")
})
