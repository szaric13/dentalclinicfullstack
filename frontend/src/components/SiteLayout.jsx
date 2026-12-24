import { Suspense } from "react"
import { Outlet } from "react-router-dom"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import Footer from "./Footer.jsx"
import Header from "./Header.jsx"
import { Loading } from "./Notice.jsx"
import styles from "./SiteLayout.module.css"

export default function SiteLayout() {
  const { t } = useLanguage()
  return (
    <>
      <a className="skip" href="#content">{t.nav.skip}</a>
      <Header />
      <main id="content" tabIndex={-1} className={styles.main}>
        <Suspense fallback={<Loading className={styles.loading} />}>
          <Outlet />
        </Suspense>
      </main>
      <Footer />
    </>
  )
}
