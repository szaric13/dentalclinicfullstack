import AxeBuilder from "@axe-core/playwright"
import { expect, test } from "@playwright/test"
import { signInAs } from "./accounts.js"

const PAGES = {
  public: ["/", "/en", "/usluge", "/usluge/stomatoloska-protetika", "/o-ordinaciji", "/galerija", "/blog",
    "/blog/zubni-implanti-ili-mostovi", "/kontakt", "/politika-privatnosti", "/nepoznato", "/login", "/register",
    "/forgot-password", "/reset-password", "/reset-password?token=x", "/doctor"],
  patient: ["/patient/dashboard", "/patient/book?service=1", "/en/patient/book"],
  admin: ["/doctor/dashboard", "/doctor/dashboard?view=week", "/doctor/dashboard?view=month", "/doctor/new",
    "/doctor/patients", "/doctor/hours", "/doctor/reviews", "/doctor/account", "/doctor/services", "/doctor/doctors",
    "/doctor/audit"],
}

test.use({ contextOptions: { reducedMotion: "reduce" } })

for (const [who, paths] of Object.entries(PAGES)) {
  for (const path of paths) {
    test(`${who}: ${path}`, async ({ page }) => {
      const problems = []
      page.on("pageerror", (error) => problems.push(error.message))
      page.on("console", (message) => message.type() === "error" && problems.push(message.text()))
      if (who !== "public") await signInAs(page, who)
      await page.goto(path)
      await expect(page.getByRole("heading", { level: 1 })).toHaveCount(1)
      await page.waitForLoadState("networkidle")

      const { violations } = await new AxeBuilder({ page })
        .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa", "best-practice"])
        .analyze()
      expect(violations.map(({ id, nodes }) => `${id}: ${nodes.map((node) => node.target).join(" | ")}`)).toEqual([])
      const excess = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
      expect(excess, "horizontal overflow").toBeLessThanOrEqual(0)
      expect(problems).toEqual([])
    })
  }
}
