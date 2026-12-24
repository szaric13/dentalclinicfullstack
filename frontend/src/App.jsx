import { lazy, Suspense, useEffect, useRef } from "react"
import { Navigate, Route, Routes, useLocation, useNavigationType } from "react-router-dom"
import { REDIRECTS, ROUTES } from "./i18n/routes.js"
import { AdminOnly, PatientOnly, StaffOnly } from "./components/Guards.jsx"
import { Loading } from "./components/Notice.jsx"
import SiteLayout from "./components/SiteLayout.jsx"
import HomePage from "./pages/site/HomePage.jsx"
import NotFoundPage from "./pages/site/NotFoundPage.jsx"

/** Every page except the first one most people see is its own file, loaded when it is opened. */
const PAGES = {
  home: HomePage,
  services: lazy(() => import("./pages/site/ServicesPage.jsx")),
  area: lazy(() => import("./pages/site/AreaPage.jsx")),
  about: lazy(() => import("./pages/site/AboutPage.jsx")),
  gallery: lazy(() => import("./pages/site/GalleryPage.jsx")),
  blog: lazy(() => import("./pages/site/BlogPage.jsx")),
  post: lazy(() => import("./pages/site/ArticlePage.jsx")),
  contact: lazy(() => import("./pages/site/ContactPage.jsx")),
  privacy: lazy(() => import("./pages/site/PrivacyPage.jsx")),
  login: lazy(() => import("./pages/auth/LoginPage.jsx")),
  register: lazy(() => import("./pages/auth/RegisterPage.jsx")),
  forgotPassword: lazy(() => import("./pages/auth/ForgotPasswordPage.jsx")),
  resetPassword: lazy(() => import("./pages/auth/ResetPasswordPage.jsx")),
}
const PATIENT_PAGES = {
  appointments: lazy(() => import("./pages/patient/AppointmentsPage.jsx")),
  book: lazy(() => import("./pages/patient/BookPage.jsx")),
}
const StaffLoginPage = lazy(() => import("./pages/auth/StaffLoginPage.jsx"))
const StaffLayout = lazy(() => import("./pages/staff/StaffLayout.jsx"))
const SchedulePage = lazy(() => import("./pages/staff/SchedulePage.jsx"))
const NewAppointmentPage = lazy(() => import("./pages/staff/NewAppointmentPage.jsx"))
const PatientsPage = lazy(() => import("./pages/staff/PatientsPage.jsx"))
const HoursPage = lazy(() => import("./pages/staff/HoursPage.jsx"))
const ReviewsPage = lazy(() => import("./pages/staff/ReviewsPage.jsx"))
const AccountPage = lazy(() => import("./pages/staff/AccountPage.jsx"))
const CatalogPage = lazy(() => import("./pages/staff/CatalogPage.jsx"))
const DoctorsPage = lazy(() => import("./pages/staff/DoctorsPage.jsx"))
const AuditPage = lazy(() => import("./pages/staff/AuditPage.jsx"))

/** One route per language for every page. */
const routesOf = (pages) =>
  Object.entries(pages).flatMap(([name, Component]) =>
    Object.values(ROUTES[name]).map((path) => <Route key={path} path={path} element={<Component />} />)
  )

export default function App() {
  useNewPage()
  return (
    <Routes>
      <Route element={<StaffOnly />}>
        <Route element={<Suspense fallback={<Loading />}><StaffLayout /></Suspense>}>
          <Route path="/doctor/dashboard" element={<SchedulePage />} />
          <Route path="/doctor/new" element={<NewAppointmentPage />} />
          <Route path="/doctor/patients" element={<PatientsPage />} />
          <Route path="/doctor/hours" element={<HoursPage />} />
          <Route path="/doctor/reviews" element={<ReviewsPage />} />
          <Route path="/doctor/account" element={<AccountPage />} />
          <Route element={<AdminOnly />}>
            <Route path="/doctor/services" element={<CatalogPage />} />
            <Route path="/doctor/doctors" element={<DoctorsPage />} />
            <Route path="/doctor/audit" element={<AuditPage />} />
          </Route>
        </Route>
      </Route>
      <Route element={<SiteLayout />}>
        {routesOf(PAGES)}
        <Route element={<PatientOnly />}>{routesOf(PATIENT_PAGES)}</Route>
        <Route path="/doctor" element={<StaffLoginPage />} />
        {Object.entries(REDIRECTS).map(([from, to]) => (
          <Route key={from} path={from} element={<Navigate to={to} replace />} />
        ))}
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}

/** What a browser does by itself between documents: starts the new page at its top, also for screen readers. */
function useNewPage() {
  const { pathname } = useLocation()
  const navigation = useNavigationType()
  const previous = useRef(pathname)
  useEffect(() => {
    if (previous.current === pathname) return
    previous.current = pathname
    if (navigation !== "POP") window.scrollTo(0, 0)
    document.getElementById("content")?.focus({ preventScroll: true })
  }, [pathname, navigation])
}
