import { expect, test } from "@playwright/test"

test("the language switch leads to the same page", async ({ page }) => {
  await page.goto("/usluge/endodoncija")
  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Endodoncija")
  await page.getByRole("link", { name: "EN English" }).filter({ visible: true }).click()
  await expect(page).toHaveURL("/en/services/endodontics")
  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Endodontics")
  await expect(page.locator("html")).toHaveAttribute("lang", "en")
  await expect(page.locator('link[rel="canonical"]')).toHaveAttribute("href", /\/en\/services\/endodontics$/)
})

test("old addresses still lead somewhere", async ({ page }) => {
  for (const [from, to] of [["/services", "/usluge"], ["/services/specialty/x", "/usluge"], ["/team", "/o-ordinaciji"],
    ["/doctor/1", "/o-ordinaciji"], ["/contact", "/kontakt"], ["/verify-phone", "/login"]]) {
    await page.goto(from)
    await expect(page).toHaveURL(to)
  }
  await page.goto("/nepoznato")
  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Ove strane nema.")
})

test("an area opens from the list and leads to its page", async ({ page }) => {
  await page.goto("/usluge")
  const area = page.getByRole("button", { name: "Implantologija" })
  await area.click()
  await expect(area).toHaveAttribute("aria-expanded", "true")
  await page.getByRole("link", { name: /Otvorite oblast.*Implantologija/ }).click()
  await expect(page).toHaveURL("/usluge/implantologija")
})

test("the menu of a small screen can be used and closed", async ({ page, isMobile }) => {
  test.skip(!isMobile, "The large screen has no such menu")
  await page.goto("/")
  await page.getByRole("button", { name: "Meni" }).click()
  await expect(page.getByRole("dialog")).toBeVisible()
  await page.keyboard.press("Escape")
  await expect(page.getByRole("dialog")).toBeHidden()
  await page.getByRole("button", { name: "Meni" }).click()
  await page.getByRole("dialog").getByRole("link", { name: "Kontakt" }).click()
  await expect(page).toHaveURL("/kontakt")
  await expect(page.getByRole("dialog")).toBeHidden()
})

test("the contact form says what is missing and sends the message", async ({ page, isMobile }) => {
  await page.goto("/kontakt")
  await page.getByRole("button", { name: "Pošaljite poruku" }).click()
  await expect(page.getByText("Upišite ime i prezime.")).toBeVisible()
  await expect(page.getByLabel("Ime i prezime")).toBeFocused()
  test.skip(isMobile, "The server accepts only a few messages from one address")

  await page.getByLabel("Ime i prezime").fill("Mira Test")
  await page.getByLabel("Email").fill("mira@demo.local")
  await page.getByRole("textbox", { name: "Poruka" }).fill("Da li radite u petak?")
  await page.getByRole("checkbox").check()
  await page.getByRole("button", { name: "Pošaljite poruku" }).click()
  await expect(page.getByRole("heading", { name: "Poruka je poslata." })).toBeFocused()
})

test("photographs open one by one and give the focus back", async ({ page }) => {
  await page.goto("/galerija")
  const first = page.getByRole("button", { name: /Uvećajte fotografiju: Ordinacija u celini/ })
  await first.click()
  await expect(page.getByText("1 / 8")).toBeVisible()
  await page.keyboard.press("ArrowRight")
  await expect(page.getByText("2 / 8")).toBeVisible()
  await page.keyboard.press("Escape")
  await expect(first).toBeFocused()
})
