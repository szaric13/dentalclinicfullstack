import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react"
import { useLocation } from "react-router-dom"
import { languageOf, pathTo } from "./routes.js"
import sr from "./sr.js"
import en from "./en.js"

const DICTIONARIES = { sr, en }
const LanguageContext = createContext(null)

/** The address decides the language, so every page can be linked, shared and indexed in both. */
export function LanguageProvider({ children }) {
  const { pathname } = useLocation()
  const lang = languageOf(pathname)
  // The current page, set by <Page>, from which the language switch finds its counterpart.
  const [current, setCurrent] = useState(null)

  useEffect(() => {
    document.documentElement.lang = lang === "sr" ? "sr-Latn" : "en"
  }, [lang])

  const to = useCallback((route, slug) => pathTo(lang, route, slug), [lang])
  const value = useMemo(
    () => ({ lang, t: DICTIONARIES[lang], to, current, setCurrent }),
    [lang, to, current]
  )
  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>
}

export function useLanguage() {
  return useContext(LanguageContext)
}
