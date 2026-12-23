import api from "./api.js"

const data = (request) => request.then((response) => response.data)

export const publicApi = {
  doctors: () => data(api.get("/public/doctors")),
  services: () => data(api.get("/public/services")),
  reviews: (doctorId) => data(api.get(`/reviews/doctors/${doctorId}`)),
  contactForm: () => data(api.get("/public/contact")),
  sendMessage: (message) => data(api.post("/public/contact", message)),
}

export const authApi = {
  registration: () => data(api.get("/auth/patient/registration")),
  register: (body) => data(api.post("/auth/patient/register", body)),
  verifyEmail: (phone, password, code) => data(api.post("/auth/patient/verify-email", { phone, password, code })),
  resendCode: (phone, password) => api.post("/auth/patient/resend-code", { phone, password }),
  patientLogin: (phone, password) => data(api.post("/auth/patient/login", { phone, password })),
  patientResetByEmail: (email) => data(api.post("/auth/patient/forgot-password", { email })),
  setPasswordByLink: (token, newPassword) => data(api.post("/auth/reset-password", { token, newPassword })),
  doctorLogin: (email, password) => data(api.post("/auth/doctor/login", { email, password })),
  doctorResetByEmail: (email) => data(api.post("/auth/doctor/forgot-password", { email })),
  /** The session is over for the user even if the server cannot be told. */
  logout: (refreshToken) => api.post("/auth/logout", { refreshToken }).catch(() => {}),
}

export const patientApi = {
  profile: () => data(api.get("/patient/profile")),
  appointments: () => data(api.get("/patient/appointments")),
  availableSlots: (doctorId, serviceId, date) =>
    data(api.get("/patient/available-slots", { params: { doctorId, serviceId, date } })),
  alternativeDates: (doctorId, serviceId, fromDate) =>
    data(api.get("/patient/alternative-dates", { params: { doctorId, serviceId, fromDate } })),
  book: (body) => data(api.post("/patient/appointments", body)),
  reschedule: (id, newStartDateTime) =>
    data(api.put(`/patient/appointments/${id}/reschedule`, { newStartDateTime })),
  cancel: (id) => api.delete(`/patient/appointments/${id}`),
  reviewedAppointments: () => data(api.get("/patient/reviewed-appointments")),
  review: (doctorId, body) => data(api.post(`/reviews/doctors/${doctorId}`, body)),
  changePassword: (body) => api.put("/patient/password", body),
}

export const doctorApi = {
  profile: () => data(api.get("/doctor/profile")),
  appointments: () => data(api.get("/doctor/appointments")),
  history: (id) => data(api.get(`/doctor/appointments/${id}/history`)),
  book: (body) => data(api.post("/doctor/appointments/manual", body)),
  confirm: (id) => data(api.put(`/doctor/appointments/${id}/confirm`)),
  noShow: (id) => data(api.put(`/doctor/appointments/${id}/no-show`)),
  cancel: (id, reason) => api.delete(`/doctor/appointments/${id}`, { data: { reason } }),
  patients: () => data(api.get("/doctor/patients")),
  patient: (id) => data(api.get(`/doctor/patients/${id}`)),
  changePatient: (id, body) => data(api.put(`/doctor/patients/${id}`, body)),
  workingHours: () => data(api.get("/doctor/working-hours")),
  saveWorkingHours: (body) => data(api.put("/doctor/working-hours", body)),
  removeWorkingHours: (day) => api.delete(`/doctor/working-hours/${day}`),
  timeOff: () => data(api.get("/doctor/time-off")),
  addTimeOff: (body) => data(api.post("/doctor/time-off", body)),
  removeTimeOff: (id) => api.delete(`/doctor/time-off/${id}`),
  changePassword: (body) => api.put("/doctor/password", body),
}

export const adminApi = {
  doctors: () => data(api.get("/admin/doctors")),
  createDoctor: (body) => data(api.post("/admin/doctors", body)),
  changeSpecialization: (id, specialization) => data(api.put(`/admin/doctors/${id}/specialization`, { specialization })),
  services: () => data(api.get("/admin/services")),
  createService: (body) => data(api.post("/admin/services", body)),
  changeService: (id, body) => data(api.put(`/admin/services/${id}`, body)),
  setDoctorActive: (id, active) => data(api.put(`/admin/doctors/${id}/${active ? "activate" : "deactivate"}`)),
  closures: () => data(api.get("/admin/closures")),
  addClosure: (body) => data(api.post("/admin/closures", body)),
  removeClosure: (id) => api.delete(`/admin/closures/${id}`),
  auditLog: (before) => data(api.get("/admin/audit-log", { params: { before } })),
}
