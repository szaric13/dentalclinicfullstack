import { fullName } from "./format.js"
import { digitsOf } from "./validation.js"

/** Without accents and capital letters, so that "zaric" finds "Zarić"; đ has no accent to remove. */
const simplified = (text) =>
  text.toLowerCase().normalize("NFD").replace(/\p{Diacritic}/gu, "").replaceAll("đ", "dj")

/** Patients whose name, phone number or email contains what was typed, by last name. */
export function findPatients(patients, search) {
  const words = simplified(search).split(/\s+/).filter(Boolean)
  const digits = /\d/.test(search) ? digitsOf(search) : ""
  return patients
    .filter((patient) => {
      const text = simplified(`${fullName(patient)} ${patient.phone} ${patient.email ?? ""}`)
      return words.every((word) => text.includes(word)) || (digits !== "" && patient.phone.includes(digits))
    })
    .sort((a, b) => a.lastName.localeCompare(b.lastName, "sr-Latn") || a.firstName.localeCompare(b.firstName, "sr-Latn"))
}
