import AxeBuilder from "@axe-core/playwright"
import { expect, test } from "@playwright/test"
import { signInAs } from "./accounts.js"

test("a new service is booked once a doctor has its area, and disappears when switched off", async ({ page }) => {
  const name = `Ugradnja implanta ${Date.now()}`
  const row = page.getByRole("listitem").filter({ hasText: name })
  const dialog = page.getByRole("dialog")
  await signInAs(page, "admin")
  await page.goto("/doctor/services")
  await page.getByRole("button", { name: "Dodajte uslugu" }).click()
  await dialog.getByRole("button", { name: "Sačuvajte" }).click()
  await expect(dialog.getByLabel("Naziv")).toBeFocused()
  await dialog.getByLabel("Naziv").fill(name)
  await dialog.getByLabel("Oblast").selectOption("Implantologija")
  await dialog.getByLabel("Trajanje u minutima").fill("90")
  await dialog.getByLabel("Cena u dinarima").fill("60.000")
  const { violations } = await new AxeBuilder({ page }).analyze()
  expect(violations.map(({ id }) => id)).toEqual([])
  await dialog.getByRole("button", { name: "Sačuvajte" }).click()
  await expect(row).toContainText("1 h 30 min")
  await expect(row).toContainText("60.000 RSD")
  await expect(row).toContainText("nijedan doktor nema ovu oblast")

  const changeArea = async (chosen) => {
    await page.goto("/doctor/doctors")
    await page.getByRole("button", { name: "Oblasti: dr Tanja Demo" }).click()
    await dialog.getByRole("checkbox", { name: "Implantologija" }).setChecked(chosen)
    await dialog.getByRole("button", { name: "Sačuvajte" }).click()
    await expect(page.getByText("Oblasti su sačuvane.")).toBeVisible()
    await page.goto("/doctor/services")
  }
  await changeArea(true)
  await expect(row).toBeVisible()
  await expect(row).not.toContainText("nijedan doktor")

  await page.goto("/usluge")
  await expect(row).toContainText("60.000 RSD")
  await page.goto("/doctor/services")
  await row.getByRole("button", { name: /^Izmenite/ }).click()
  await dialog.getByLabel("Cena u dinarima").fill("")
  await dialog.getByRole("checkbox").uncheck()
  await dialog.getByRole("button", { name: "Sačuvajte" }).click()
  await expect(row).toContainText("Isključena")
  await expect(row).toContainText("Cena na upit")
  await page.goto("/usluge")
  await expect(page.getByRole("heading", { name: "Konsultacija" })).toBeVisible()
  await expect(row).toHaveCount(0)
  await changeArea(false)
})
