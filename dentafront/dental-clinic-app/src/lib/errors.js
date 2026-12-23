/** What went wrong, in the language of the page. The API writes its own messages in Serbian. */
export function errorText(error, { lang, t }) {
  if (!error?.response) return t.errors.network
  const { code, detail } = error.response.data || {}
  if (error.response.status >= 500 && code !== "CONTACT_UNAVAILABLE") return t.errors.generic
  if (lang === "en") return t.errors.codes[code] || t.errors.generic
  return detail || t.errors.generic
}

export function errorCode(error) {
  return error?.response?.data?.code
}
