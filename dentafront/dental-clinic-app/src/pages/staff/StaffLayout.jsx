import { Suspense } from "react"
import { Helmet } from "react-helmet-async"
import { Link, NavLink, Outlet, useLocation } from "react-router-dom"
import { CalendarDays, ClipboardList, Clock3, ContactRound, ListChecks, LogOut, Plus, Star, UserRound, UsersRound } from "lucide-react"
import logo from "../../assets/logo.svg"
import { useAuth } from "../../lib/AuthContext.jsx"
import { fullName } from "../../lib/format.js"
import Button from "../../components/Button.jsx"
import { LoadError, Loading } from "../../components/Notice.jsx"
import { StaffDataProvider, useStaffData } from "./StaffData.jsx"
import styles from "./StaffLayout.module.css"

const TABS = [
  ["/doctor/dashboard", "Raspored", CalendarDays],
  ["/doctor/patients", "Pacijenti", ContactRound],
  ["/doctor/hours", "Radno vreme", Clock3],
  ["/doctor/reviews", "Ocene", Star],
  ["/doctor/account", "Nalog", UserRound],
]
/** On a phone these are reached from the account screen. */
export const ADMIN_TABS = [
  ["/doctor/services", "Usluge", ClipboardList],
  ["/doctor/doctors", "Doktori", UsersRound],
  ["/doctor/audit", "Evidencija", ListChecks],
]

export default function StaffLayout() {
  return (
    <StaffDataProvider>
      <Shell />
    </StaffDataProvider>
  )
}

function Shell() {
  const { isAdmin, signOut } = useAuth()
  const { loaded, error, reload, profile } = useStaffData()
  const { pathname } = useLocation()
  return (
    <div className={styles.shell}>
      <Helmet>
        <title>Panel | Stomatološka ordinacija dr Zarić</title>
        <meta name="robots" content="noindex" />
      </Helmet>
      <a className="skip" href="#content">Preskočite na sadržaj</a>
      <header className={styles.side}>
        <Link to="/" className={styles.logo} aria-label="Sajt ordinacije">
          <img src={logo} alt="" width="46" height="37" />
        </Link>
        <Button to="/doctor/new" size="small" className={styles.newWide}><Plus size={18} aria-hidden="true" /> Novi termin</Button>
        <nav className={styles.nav} aria-label="Panel">
          {TABS.map(([to, label, Icon]) => <Tab key={to} {...{ to, label, Icon }} />)}
          {isAdmin && ADMIN_TABS.map(([to, label, Icon]) => <Tab key={to} {...{ to, label, Icon }} wideOnly />)}
        </nav>
        <div className={styles.me}>
          {profile && <p><strong>dr {fullName(profile)}</strong></p>}
          <button type="button" onClick={() => signOut("/doctor")}>
            <LogOut size={18} strokeWidth={1.75} aria-hidden="true" /> <span>Odjavite se</span>
          </button>
        </div>
      </header>
      <main id="content" tabIndex={-1} className={styles.main}>
        {error && !loaded && <LoadError message="Panel trenutno ne može da se učita." onRetry={reload} />}
        {!error && !loaded && <Loading />}
        {loaded && <Suspense fallback={<Loading />}><Outlet /></Suspense>}
        {pathname === "/doctor/dashboard" && (
          <Link to="/doctor/new" className={styles.newNarrow} aria-label="Novi termin"><Plus size={24} aria-hidden="true" /></Link>
        )}
      </main>
    </div>
  )
}

function Tab({ to, label, Icon, wideOnly }) {
  return (
    <NavLink to={to} className={wideOnly ? styles.wideOnly : undefined}>
      <Icon size={20} strokeWidth={1.75} aria-hidden="true" />
      <span>{label}</span>
    </NavLink>
  )
}
