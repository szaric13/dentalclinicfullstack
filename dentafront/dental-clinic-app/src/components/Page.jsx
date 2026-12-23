import { useEffect } from "react"
import { Helmet } from "react-helmet-async"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { pathTo } from "../i18n/routes.js"

/** Where the public pages are indexed, whichever address this copy of the application is served from. */
const SITE_URL = import.meta.env.VITE_SITE_URL || "https://drzaric.rs"

/**
 * What browsers, search engines and the language switch need to know about a page.
 *
 * @param route   key in ROUTES
 * @param slugs   the changing part of the address in every language, for areas and articles
 * @param noindex for pages that make sense only to the person using them
 */
export default function Page({ title, description, route, slugs, noindex, children }) {
  const { lang, t, setCurrent } = useLanguage()

  // Compared by value: callers write the object inline, so it is a new one in every render.
  const { sr, en } = slugs || {}
  useEffect(() => {
    setCurrent({ route, slugs: { sr, en } })
  }, [route, sr, en, setCurrent])

  const address = (language) => SITE_URL + pathTo(language, route, slugs?.[language])
  return (
    <>
      <Helmet>
        <title>{`${title} | ${t.site.name}`}</title>
        {description && <meta name="description" content={description} />}
        {noindex && <meta name="robots" content="noindex" />}
        {!noindex && <link rel="canonical" href={address(lang)} />}
        {!noindex && <link rel="alternate" hrefLang="sr-Latn" href={address("sr")} />}
        {!noindex && <link rel="alternate" hrefLang="en" href={address("en")} />}
      </Helmet>
      {children}
    </>
  )
}
