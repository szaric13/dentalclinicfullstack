import assert from "node:assert/strict"
import { test } from "node:test"
import { findPatients } from "../src/lib/patients.js"

const patients = [
  { firstName: "Željko", lastName: "Žikić", phone: "0641112223", email: null },
  { firstName: "Ana", lastName: "Đurić", phone: "0652223334", email: "ana@primer.rs" },
  { firstName: "Mira", lastName: "Čolić", phone: "0601234567", email: null },
]
const found = (search) => findPatients(patients, search).map((patient) => patient.firstName)

test("patients are found by name without accents, by phone however it is written, and by email", () => {
  assert.deepEqual(found("zikic zeljko"), ["Željko"])
  assert.deepEqual(found("djuric 065"), ["Ana"])
  assert.deepEqual(found("+381 64 111"), ["Željko"])
  assert.deepEqual(found("060/123"), ["Mira"])
  assert.deepEqual(found("ANA@"), ["Ana"])
  assert.deepEqual(found("nema"), [])
})

test("all patients are listed in Serbian alphabetical order", () => {
  assert.deepEqual(found(" "), ["Mira", "Ana", "Željko"])
})
