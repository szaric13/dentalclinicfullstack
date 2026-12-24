import { createContext, useContext, useEffect, useMemo } from "react"
import { useLoad } from "../../hooks/useLoad.js"
import { useAuth } from "../../lib/AuthContext.jsx"
import { adminApi, doctorApi } from "../../lib/services.js"

const StaffDataContext = createContext(null)
/** Patients book while the panel is open. */
const REFRESH_MILLISECONDS = 60_000

/** What several screens of the panel need: loaded once, and again after every change. */
export function StaffDataProvider({ children }) {
  const { isAdmin } = useAuth()
  const { data, error, reload } = useLoad(async () => {
    const [profile, appointments, workingHours, timeOff, closures] = await Promise.all([
      doctorApi.profile(),
      doctorApi.appointments(),
      doctorApi.workingHours(),
      doctorApi.timeOff(),
      // Only administrators may see them. For the others the server still refuses to book on such days.
      isAdmin ? adminApi.closures() : [],
    ])
    return { profile, appointments, workingHours, timeOff, closures }
  }, [isAdmin])

  useEffect(() => {
    const refresh = () => document.visibilityState === "visible" && reload()
    const timer = setInterval(refresh, REFRESH_MILLISECONDS)
    document.addEventListener("visibilitychange", refresh)
    return () => {
      clearInterval(timer)
      document.removeEventListener("visibilitychange", refresh)
    }
  }, [reload])

  const value = useMemo(() => ({ ...data, loaded: Boolean(data), error, reload }), [data, error, reload])
  return <StaffDataContext.Provider value={value}>{children}</StaffDataContext.Provider>
}

export function useStaffData() {
  return useContext(StaffDataContext)
}
