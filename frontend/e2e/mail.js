const MAILPIT = process.env.MAILPIT_URL || "http://localhost:8025"

/** The first match in an email to this address; the application delivers within seconds. */
export async function fromMail(request, address, pattern) {
  for (let attempt = 0; attempt < 30; attempt++) {
    const { messages } = await (await request.get(`${MAILPIT}/api/v1/search?query=to:"${address}"`)).json()
    // Newest first.
    for (const { ID } of messages) {
      const { Text } = await (await request.get(`${MAILPIT}/api/v1/message/${ID}`)).json()
      const match = Text.match(pattern)
      if (match) return match[1] ?? match[0]
    }
    await new Promise((resolve) => setTimeout(resolve, 700))
  }
  throw new Error(`No email to ${address} matches ${pattern}`)
}

export async function forgetMail(request, address) {
  await request.delete(`${MAILPIT}/api/v1/search?query=to:"${address}"`)
}
