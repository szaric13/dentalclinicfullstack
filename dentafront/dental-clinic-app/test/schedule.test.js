import assert from "node:assert/strict"
import { test } from "node:test"
import { freePeriods, freeStarts, halfHours, patientsOf } from "../src/lib/schedule.js"

const TUESDAY = "2026-12-29"
const HOURS = [{ dayOfWeek: 2, startTime: "08:00:00", endTime: "12:00:00", breakStart: "10:00:00", breakEnd: "10:30:00" }]
const EARLIER = new Date("2026-12-01T08:00:00")
const booked = (from, to) => ({ start: `${TUESDAY}T${from}:00`, end: `${TUESDAY}T${to}:00` })

test("an appointment fits between others and never runs into the break", () => {
  assert.deepEqual(freeStarts(TUESDAY, HOURS, [booked("08:30", "09:00")], 60, EARLIER), ["09:00", "10:30", "11:00"])
})

test("free time is joined into periods", () => {
  assert.deepEqual(freePeriods(TUESDAY, HOURS, [booked("08:30", "09:00")], EARLIER), [
    ["08:00", "08:30"], ["09:00", "10:00"], ["10:30", "12:00"],
  ])
})

test("absences of several days leave nothing free", () => {
  const absence = { start: "2026-12-28T00:00:00", end: "2026-12-31T00:00:00" }
  assert.deepEqual(freePeriods(TUESDAY, HOURS, [absence], EARLIER), [])
  // One that ends at midnight before the day does not touch it.
  assert.equal(freePeriods(TUESDAY, HOURS, [{ ...absence, end: `${TUESDAY}T00:00:00` }], EARLIER).length, 2)
})

test("what has passed cannot be booked, nor can days off", () => {
  assert.deepEqual(freeStarts(TUESDAY, HOURS, [], 30, new Date(`${TUESDAY}T11:00:00`)), ["11:30"])
  assert.deepEqual(freeStarts(TUESDAY, HOURS, [], 30, new Date("2026-12-30T08:00:00")), [])
  assert.deepEqual(freeStarts("2026-12-30", HOURS, [], 30, EARLIER), [])
})

test("lists of times include both ends", () => {
  assert.deepEqual(halfHours("08:00", "09:00"), ["08:00", "08:30", "09:00"])
})

test("every patient is offered once", () => {
  const appointments = ["1", "2", "1"].map((patientPhone) => ({ patientPhone, patientName: `P${patientPhone}` }))
  assert.deepEqual(patientsOf(appointments), [{ phone: "1", name: "P1" }, { phone: "2", name: "P2" }])
})
