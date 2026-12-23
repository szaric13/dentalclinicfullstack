import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react"
import { useLocation } from "react-router-dom"
import { session, setSessionEndHandler } from "./api.js"
import { authApi } from "./services.js"

const AuthContext = createContext(null)

/** The role inside the access token. It only decides what is shown; the server checks every request itself. */
function tokenRole() {
  try {
    const payload = session.accessToken.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")
    return JSON.parse(atob(payload)).role
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const { pathname } = useLocation()
  const [role, setRole] = useState(tokenRole)
  // Where the guard of the current page sends somebody who has just signed out, instead of to the login page.
  const [signedOutTo, setSignedOutTo] = useState(null)

  useEffect(() => setSignedOutTo(null), [pathname])

  useEffect(() => {
    setSessionEndHandler(() => setRole(null))
    // Signing in or out in another tab.
    const sync = (event) => {
      if (event.key === "accessToken" || event.key === null) setRole(tokenRole())
    }
    window.addEventListener("storage", sync)
    return () => window.removeEventListener("storage", sync)
  }, [])

  const signIn = useCallback((tokens, kind) => {
    session.set({ ...tokens, role: kind })
    setRole(tokenRole())
  }, [])

  /** Offered only on pages that need an account, so leaving is the job of their guard. */
  const signOut = useCallback((destination) => {
    authApi.logout(session.refreshToken)
    session.clear()
    setSignedOutTo(destination)
    setRole(null)
  }, [])

  const value = useMemo(
    () => ({
      isPatient: role === "PATIENT",
      isStaff: role === "DOCTOR" || role === "ADMIN",
      isAdmin: role === "ADMIN",
      signedOutTo,
      signIn,
      signOut,
    }),
    [role, signedOutTo, signIn, signOut]
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
