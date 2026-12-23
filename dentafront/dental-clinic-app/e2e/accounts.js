const PASSWORD = "demo-lozinka"

/** Signs in through the API, which sets the cookie, and hands over the rest before the first page opens. */
export async function signInAs(page, who) {
  const doctor = who !== "patient"
  const response = await page.request.post(`/api/auth/${doctor ? "doctor" : "patient"}/login`, {
    data: doctor ? { email: `${who}@demo.local`, password: PASSWORD } : { phone: "0640000001", password: PASSWORD },
  })
  if (!response.ok()) throw new Error(`Demo account ${who}: ${response.status()} ${await response.text()}`)
  const session = { ...(await response.json()), role: doctor ? "DOCTOR" : "PATIENT" }
  await page.addInitScript((values) => {
    // Only once: a reload must not bring back a session that has ended.
    if (sessionStorage.getItem("prepared")) return
    sessionStorage.setItem("prepared", "yes")
    Object.entries(values).forEach(([key, value]) => localStorage.setItem(key, value))
  }, session)
}
