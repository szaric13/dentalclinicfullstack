import { expect, test } from "@playwright/test"
import { signInAs } from "./accounts.js"

test.describe.configure({ mode: "serial" })

test("a visitor is asked to sign in and then continues with the chosen service", async ({ page }) => {
  await page.goto("/usluge")
  await page.getByRole("link", { name: "Zakažite: Konsultacija" }).click()
  await expect(page.getByText("Prijavite se da biste videli slobodne termine")).toBeVisible()
  await page.getByLabel("Broj telefona").fill("064 000 0001")
  await page.getByRole("textbox", { name: "Lozinka" }).fill("pogresna-lozinka")
  await page.getByRole("button", { name: "Prijavite se" }).click()
  await expect(page.getByRole("alert")).toHaveText("Pogrešni podaci za prijavu.")
  await page.getByRole("textbox", { name: "Lozinka" }).fill("demo-lozinka")
  await page.getByRole("button", { name: "Prijavite se" }).click()
  await expect(page).toHaveURL(/\/patient\/book\?service=1$/)
  await expect(page.getByRole("radio", { name: /Konsultacija/ })).toBeChecked()
})

test("an appointment is booked, confirmed by the doctor, moved and cancelled", async ({ browser, page }) => {
  const patient = page
  await signInAs(patient, "patient")
  await patient.goto("/patient/book?service=1")
  await patient.getByRole("radio", { name: "dr Nenad Demo" }).check()
  await expect(patient.getByRole("button", { name: "Zakažite termin" })).toBeDisabled()

  // A day a few weeks ahead, where nobody else has booked.
  for (let week = 0; week < 5; week++) await patient.getByRole("button", { name: "Sledeća nedelja" }).click()
  await patient.getByRole("radio", { name: /^sreda/ }).check()
  await patient.getByRole("radio", { name: "10:00" }).check()
  await patient.getByLabel("Napomena").fill("Test u pregledaču")
  await patient.getByRole("button", { name: "Zakažite termin" }).click()
  await expect(patient.getByRole("heading", { name: "Zahtev je poslat." })).toBeFocused()
  const [download] = await Promise.all([
    patient.waitForEvent("download"),
    patient.getByRole("button", { name: "Dodajte u kalendar" }).click(),
  ])
  expect(download.suggestedFilename()).toMatch(/^termin-.*\.ics$/)

  const doctor = await (await browser.newContext()).newPage()
  await signInAs(doctor, "admin")
  await doctor.goto("/doctor/dashboard")
  await doctor.getByRole("complementary").getByRole("button", { name: /^Sreda.* u 10:00/ }).click()
  await expect(doctor.getByRole("dialog").getByText("Napomena: Test u pregledaču")).toBeVisible()
  await doctor.getByRole("button", { name: "Potvrdite termin" }).click()
  await expect(doctor.getByText("Termin je potvrđen.")).toBeVisible()

  await patient.goto("/patient/dashboard")
  const appointment = patient.locator("section, li").filter({ hasText: "10:00" }).filter({ hasText: "Potvrđen" }).last()
  await appointment.getByRole("button", { name: "Pomerite" }).click()
  const dialog = patient.getByRole("dialog")
  for (let week = 0; week < 5; week++) await dialog.getByRole("button", { name: "Sledeća nedelja" }).click()
  await dialog.getByRole("radio", { name: /^četvrtak/ }).check()
  await dialog.getByRole("radio", { name: "11:00" }).check()
  await dialog.getByRole("button", { name: "Pomerite termin" }).click()
  await expect(patient.getByText("Termin je pomeren. Čeka potvrdu ordinacije.")).toBeVisible()

  const moved = patient.locator("section, li").filter({ hasText: "11:00" }).filter({ hasText: "Čeka potvrdu" }).last()
  await moved.getByRole("button", { name: "Otkažite" }).click()
  await dialog.getByRole("button", { name: "Otkažite termin" }).click()
  await expect(patient.getByText("Termin je otkazan.")).toBeVisible()
  await expect(dialog).toBeHidden()
  await doctor.context().close()
})

test("signing out ends at the home page and closes the account", async ({ page }) => {
  await signInAs(page, "patient")
  await page.goto("/patient/dashboard")
  await page.getByRole("button", { name: "Odjavite se" }).click()
  await expect(page).toHaveURL("/")
  await page.goBack()
  await page.goto("/patient/dashboard")
  await expect(page).toHaveURL("/login")
})

test("the doctor books for a patient on the phone and records an absence", async ({ page }) => {
  await signInAs(page, "doktor")
  await page.goto("/doctor/new")
  // The day after a Sunday some weeks ahead is a working day of the demo account.
  const monday = new Date()
  monday.setDate(monday.getDate() + 36 - ((monday.getDay() + 6) % 7) - 1)
  const date = monday.toLocaleDateString("sv-SE")
  await page.getByLabel("Datum").fill(date)
  const time = page.getByRole("radio").first()
  const chosen = await time.getAttribute("value")
  await time.check()
  await page.getByRole("button", { name: "Zakažite termin" }).click()
  await expect(page.getByText("Upišite broj telefona, 9 do 15 cifara.")).toBeVisible()
  await page.getByLabel("Broj telefona").fill("064 999 8877")
  await page.getByLabel("Ime", { exact: true }).fill("Vera")
  await page.getByLabel("Prezime").fill("Telefon")
  await page.getByRole("button", { name: "Zakažite termin" }).click()
  await expect(page).toHaveURL(`/doctor/dashboard?view=day&date=${date}`)
  await page.getByRole("listitem").filter({ hasText: new RegExp(`^${chosen}`) }).filter({ hasText: "Potvrđen" })
    .getByRole("button", { name: "Vera Telefon" }).click()

  const dialog = page.getByRole("dialog")
  await dialog.getByRole("button", { name: "Otkažite termin" }).click()
  await dialog.getByLabel("Razlog otkazivanja").fill("Test")
  await dialog.getByRole("button", { name: "Otkažite termin" }).click()
  await expect(page.getByText("Termin je otkazan.")).toBeVisible()

  await page.goto("/doctor/hours")
  await page.getByRole("button", { name: "Dodajte" }).click()
  await dialog.getByLabel("Prvi dan").fill(date)
  await dialog.getByLabel("Poslednji dan").fill(date)
  await dialog.getByLabel("Razlog").fill("Kongres")
  await dialog.getByRole("button", { name: "Sačuvajte" }).click()
  const absence = page.getByRole("listitem").filter({ hasText: "Kongres" })
  await expect(absence).toBeVisible()
  await absence.getByRole("button", { name: /^Obrišite/ }).click()
  await expect(absence).toBeHidden()
})
