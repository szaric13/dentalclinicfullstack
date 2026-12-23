import { Navigate, Outlet, useLocation } from "react-router-dom"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { useAuth } from "../lib/AuthContext.jsx"

/** Signed-out visitors sign in first and then come back to the page they asked for. */
export function PatientOnly() {
  const { to } = useLanguage()
  const { isPatient, isStaff, signedOutTo } = useAuth()
  const location = useLocation()
  if (isPatient) return <Outlet />
  if (signedOutTo) return <Navigate to={signedOutTo} replace />
  if (isStaff) return <Navigate to="/doctor/dashboard" replace />
  return <Navigate to={to("login")} replace state={{ from: location.pathname + location.search }} />
}

export function StaffOnly() {
  const { isStaff, signedOutTo } = useAuth()
  const location = useLocation()
  if (isStaff) return <Outlet />
  if (signedOutTo) return <Navigate to={signedOutTo} replace />
  return <Navigate to="/doctor" replace state={{ from: location.pathname + location.search }} />
}

export function AdminOnly() {
  const { isAdmin } = useAuth()
  return isAdmin ? <Outlet /> : <Navigate to="/doctor/dashboard" replace />
}
