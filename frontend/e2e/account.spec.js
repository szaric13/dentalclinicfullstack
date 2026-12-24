import { expect, test } from "@playwright/test"
import { signInAs } from "./accounts.js"
import { forgetMail, fromMail } from "./mail.js"

const CODE = /kod je (\d{6})/
const LINK = /\/reset-password\?token=\S+/

/** Different in every run, so that the tests can be repeated on the same database. */
function newPatient() {
  const digits = String(Date.now()).slice(-7) + Math.floor(Math.random() * 10)
  return { phone: `06${digits}`, email: `pacijent${digits}@demo.local` }
}

const password = (page, name = "Lozinka") => page.getByRole("textbox", { name, exact: true })

async function fillRegistration(page, { phone, email }) {
  await page.getByLabel("Ime", { exact: true }).fill("Nova")
  await page.getByLabel("Prezime").fill("Pacijentkinja")
  await page.getByLabel("Broj telefona").fill(phone)
  await page.getByLabel("Email").fill(email)
  await password(page).fill("prva-lozinka")
  await page.getByRole("button", { name: "Otvorite nalog" }).click()
}

test("a new patient corrects a mistyped email, enters the code and goes on to book", async ({ page }) => {
  const { phone, email } = newPatient()
  await page.goto("/patient/book?service=1")
  await page.getByRole("link", { name: "Otvorite nalog" }).click()
  await page.getByRole("button", { name: "Otvorite nalog" }).click()
  await expect(page.getByLabel("Ime", { exact: true })).toBeFocused()

  await fillRegistration(page, { phone: `+381 ${phone.slice(1)}`, email: `x${email}` })
  await expect(page.getByRole("heading", { name: "Upišite kod iz emaila" })).toBeFocused()
  await page.getByRole("button", { name: "Ispravite podatke" }).click()
  await page.getByLabel("Email").fill(email)
  await page.getByRole("button", { name: "Otvorite nalog" }).click()
  await expect(page.getByText(`Poslali smo kod od šest cifara na ${email}.`)).toBeVisible()

  await page.getByLabel("Kod iz emaila").fill("12")
  await page.getByRole("button", { name: "Potvrdite email" }).click()
  await expect(page.getByText("Upišite šest cifara iz poruke.")).toBeVisible()
  await page.getByLabel("Kod iz emaila").fill(await fromMail(page.request, email, CODE))
  await page.getByRole("button", { name: "Potvrdite email" }).click()
  await expect(page).toHaveURL(/\/patient\/book\?service=1$/)
  await expect(page.getByRole("radio", { name: /Konsultacija/ })).toBeChecked()
})

test("signing in finishes a registration that was left without the code", async ({ page }) => {
  const patient = newPatient()
  await page.goto("/register")
  await fillRegistration(page, patient)
  await fromMail(page.request, patient.email, CODE)
  await forgetMail(page.request, patient.email)

  await page.goto("/login")
  await page.getByLabel("Broj telefona").fill(patient.phone)
  await password(page).fill("prva-lozinka")
  await page.getByRole("button", { name: "Prijavite se" }).click()
  await expect(page.getByText("Email još nije potvrđen")).toBeVisible()
  await page.getByLabel("Kod iz emaila").fill(await fromMail(page.request, patient.email, CODE))
  await page.getByRole("button", { name: "Potvrdite email" }).click()
  await expect(page).toHaveURL("/patient/dashboard")
})

test("a patient who called the clinic opens an account with the email the doctor wrote down", async ({ browser, page }) => {
  const { phone, email } = newPatient()
  const doctor = await (await browser.newContext()).newPage()
  await signInAs(doctor, "doktor")
  await doctor.goto("/doctor/new")
  const friday = new Date()
  friday.setDate(friday.getDate() + 46 - ((friday.getDay() + 6) % 7))
  await doctor.getByLabel("Datum").fill(friday.toLocaleDateString("sv-SE"))
  await doctor.getByRole("radio").last().check()
  await doctor.getByLabel("Broj telefona").fill(phone)
  await doctor.getByLabel("Ime", { exact: true }).fill("Vesna")
  await doctor.getByLabel("Prezime").fill("Sa telefona")
  await doctor.getByLabel("Email").fill(email)
  await doctor.getByRole("button", { name: "Zakažite termin" }).click()
  await expect(doctor.getByText(/^Zakazano:/)).toBeVisible()
  await doctor.context().close()

  await page.goto("/register")
  await fillRegistration(page, { phone, email })
  await expect(page.getByText("Ordinacija već ima Vaše podatke.")).toBeVisible()
  await expect(page.getByLabel("Email")).toHaveValue(email)
  await page.getByRole("button", { name: "Pošaljite link" }).click()
  await expect(page.getByRole("heading", { name: "Proverite email" })).toBeVisible()

  const link = await fromMail(page.request, email, LINK)
  await page.goto(link)
  await password(page, "Nova lozinka").fill("moja-lozinka")
  await page.getByRole("button", { name: "Sačuvajte lozinku" }).click()
  await page.getByLabel("Broj telefona").fill(phone)
  await password(page).fill("moja-lozinka")
  await page.getByRole("button", { name: "Prijavite se" }).click()
  const appointment = page.getByRole("region", { name: "Sledeći termin" })
  await expect(appointment).toContainText("Konsultacija")

  // The link works once, and the free time is given back.
  await appointment.getByRole("button", { name: "Otkažite" }).click()
  await page.getByRole("dialog").getByRole("button", { name: "Otkažite termin" }).click()
  await expect(page.getByText("Termin je otkazan.")).toBeVisible()
  await page.goto(link)
  await password(page, "Nova lozinka").fill("druga-lozinka")
  await page.getByRole("button", { name: "Sačuvajte lozinku" }).click()
  await expect(page.getByRole("alert")).toHaveText("Link je neispravan, istekao ili iskorišćen.")
})
