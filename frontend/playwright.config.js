import { defineConfig, devices } from "@playwright/test"

/** Runs against a started stack with the demo accounts of dev/seed.sql: docker compose up --build -d */
export default defineConfig({
  testDir: "./e2e",
  timeout: 45_000,
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: process.env.BASE_URL || "http://localhost:8080",
    locale: "sr-Latn-RS",
    timezoneId: "Europe/Belgrade",
    actionTimeout: 8_000,
    screenshot: "only-on-failure",
  },
  projects: [
    { name: "desktop", use: { ...devices["Desktop Chrome"], viewport: { width: 1440, height: 900 } } },
    // Accounts are shared, so what changes data runs once; the small screen is checked by the other files.
    { name: "phone", use: { ...devices["Pixel 7"] }, testIgnore: "**/{appointments,account,administration}.spec.js" },
  ],
})
