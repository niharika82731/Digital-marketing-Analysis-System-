import axios from 'axios'

// One axios instance for the whole app. Every request automatically carries the JWT.
const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api' })

api.interceptors.request.use((cfg) => {
  const t = localStorage.getItem('token')
  if (t) cfg.headers.Authorization = `Bearer ${t}`
  return cfg
})

/** Turns any axios error into a friendly message (+ per-field errors from validation). */
export function errorInfo(err) {
  if (!err.response) return { message: 'Cannot reach the server right now (it may be waking up). Please try again in a moment.', fields: {} }
  const d = err.response.data || {}
  return { message: d.message || 'Request failed', fields: d.errors || {} }
}
export default api
