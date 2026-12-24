/** Spaces, dashes and brackets are how people write numbers; the API takes digits only. */
export function digitsOf(phone) {
  const digits = phone.replace(/[^\d+]/g, "")
  // Patients are stored with the national form, 0641234567, whichever way they type it.
  return digits.replace(/^(\+|00)381/, "0").replace(/\D/g, "")
}

export const isPhone = (phone) => /^\d{9,15}$/.test(digitsOf(phone))
export const isEmail = (email) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())
export const isPassword = (password) => password.length >= 8
export const isCode = (code) => /^\d{6}$/.test(code.trim())
