import axios from "axios"

const API_BASE = import.meta.env.VITE_API_BASE_URL || "/api"
const KEYS = ["accessToken", "refreshToken", "role"]

/** The tokens and the kind of account ("PATIENT" or "DOCTOR") of this browser, shared by all its tabs. */
export const session = {
  get accessToken() {
    return localStorage.getItem("accessToken")
  },
  get refreshToken() {
    return localStorage.getItem("refreshToken")
  },
  get role() {
    return localStorage.getItem("role")
  },
  set(values) {
    KEYS.filter((key) => values[key]).forEach((key) => localStorage.setItem(key, values[key]))
  },
  clear() {
    KEYS.forEach((key) => localStorage.removeItem(key))
  },
}

const api = axios.create({ baseURL: API_BASE, headers: { "Content-Type": "application/json" } })

api.interceptors.request.use((config) => {
  const token = session.accessToken
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

let onSessionEnd = () => {}

/** Called when the server no longer accepts the session; the application then shows the login page. */
export function setSessionEndHandler(handler) {
  onSessionEnd = handler
}

function endSession() {
  session.clear()
  onSessionEnd()
}

let refreshInProgress = null

/**
 * A refresh token works once, so requests that fail together share one refresh. Another tab may have used the
 * token first; then its result is already in localStorage and is taken from there.
 */
function refreshAccessToken() {
  refreshInProgress ??= (async () => {
    const refreshToken = session.refreshToken
    const role = (session.role || "patient").toLowerCase()
    try {
      const { data } = await axios.post(`${API_BASE}/auth/${role}/refresh`, { refreshToken })
      session.set(data)
      return data.accessToken
    } catch (error) {
      await new Promise((resolve) => setTimeout(resolve, 500))
      if (session.refreshToken && session.refreshToken !== refreshToken) return session.accessToken
      throw error
    }
  })().finally(() => {
    refreshInProgress = null
  })
  return refreshInProgress
}

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config
    const expired = error.response?.status === 401 && !original.url?.startsWith("/auth/")
    if (!expired || original._retry) return Promise.reject(error)

    original._retry = true
    if (!session.refreshToken) {
      endSession()
      return Promise.reject(error)
    }
    try {
      original.headers.Authorization = `Bearer ${await refreshAccessToken()}`
    } catch (refreshError) {
      // Only a rejected token ends the session; a network failure does not.
      if (refreshError.response?.status === 401) endSession()
      return Promise.reject(refreshError)
    }
    return api(original)
  }
)

export default api
