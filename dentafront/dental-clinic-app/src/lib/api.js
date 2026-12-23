import axios from "axios"

export const API_BASE = import.meta.env.VITE_API_BASE_URL || "/api"

export const storage = {
  get accessToken() {
    return localStorage.getItem("accessToken")
  },
  get refreshToken() {
    return localStorage.getItem("refreshToken")
  },
  get role() {
    return localStorage.getItem("role")
  },
  set({ accessToken, refreshToken, role }) {
    if (accessToken) localStorage.setItem("accessToken", accessToken)
    if (refreshToken) localStorage.setItem("refreshToken", refreshToken)
    if (role) localStorage.setItem("role", role)
  },
  clear() {
    localStorage.removeItem("accessToken")
    localStorage.removeItem("refreshToken")
    localStorage.removeItem("role")
  },
}

const api = axios.create({
  baseURL: API_BASE,
  headers: { "Content-Type": "application/json" },
})

api.interceptors.request.use((config) => {
  const token = storage.accessToken
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function endSession() {
  storage.clear()
  if (window.location.pathname !== "/login") {
    window.location.href = "/login"
  }
}

let refreshInProgress = null

/**
 * A refresh token works once, so requests that fail together share one refresh. Another tab may have used the
 * token first; then its result is already in localStorage and is taken from there.
 */
function refreshAccessToken() {
  refreshInProgress ??= (async () => {
    const refreshToken = storage.refreshToken
    const role = (storage.role || "patient").toLowerCase()
    try {
      const { data } = await axios.post(`${API_BASE}/auth/${role}/refresh`, { refreshToken })
      storage.set(data)
      return data.accessToken
    } catch (error) {
      await new Promise((resolve) => setTimeout(resolve, 500))
      if (storage.refreshToken && storage.refreshToken !== refreshToken) return storage.accessToken
      throw error
    }
  })().finally(() => {
    refreshInProgress = null
  })
  return refreshInProgress
}

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config
    const expired = error.response?.status === 401 && !original.url?.startsWith("/auth/")
    if (!expired || original._retry) return Promise.reject(error)

    original._retry = true
    if (!storage.refreshToken) {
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
