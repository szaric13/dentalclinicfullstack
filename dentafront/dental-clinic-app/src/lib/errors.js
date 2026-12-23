/** What went wrong, in the language of the page. The API writes its own messages in Serbian. */
export function errorText(error, { lang, t }) {
  if (!error?.response) return t.errors.network
  const { code, detail } = error.response.data || {}
  // 503 with a code is a part of the clinic's setup that is switched off, not a failure.
  if (error.response.status >= 500 && !(error.response.status === 503 && code)) return t.errors.generic
  if (lang === "en") return t.errors.codes[code] || t.errors.generic
  return detail || t.errors.generic
}

export function errorCode(error) {
  return error?.response?.data?.code
}
