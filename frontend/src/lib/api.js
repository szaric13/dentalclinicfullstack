import axios from "axios"

const API_BASE = import.meta.env.VITE_API_BASE_URL || "/api"
const KEYS = ["accessToken", "role"]
// Left by earlier versions; nothing reads it, and it does not belong here.
localStorage.removeItem("refreshToken")

/**
 * The access token, valid for minutes, and the kind of account ("PATIENT" or "DOCTOR") of this browser, shared by
 * all its tabs. The token that renews it is in a cookie that scripts cannot read.
 */
export const session = {
  get accessToken() {
    return localStorage.getItem("accessToken")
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
 * A session cookie works once, so requests that fail together share one refresh. Another tab may have used it
 * first; then its result is already in localStorage and is taken from there.
 */
function refreshAccessToken() {
  refreshInProgress ??= (async () => {
    const expired = session.accessToken
    try {
      const { data } = await axios.post(`${API_BASE}/auth/${session.role.toLowerCase()}/refresh`)
      session.set(data)
      return data.accessToken
    } catch (error) {
      await new Promise((resolve) => setTimeout(resolve, 500))
      if (session.accessToken && session.accessToken !== expired) return session.accessToken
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
    if (!session.role) {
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
