const number = new Intl.NumberFormat("sr-RS", { maximumFractionDigits: 0 })

/** "2.000 RSD", or null when the clinic has not published a price. */
export function formatPrice(price) {
  return price == null ? null : `${number.format(price)} RSD`
}

export function formatDuration(minutes) {
  if (minutes < 60) return `${minutes} min`
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  return rest ? `${hours} h ${rest} min` : `${hours} h`
}

/** "4,8" or "4.8" */
export function formatRating(value, lang) {
  return lang === "en" ? value.toFixed(1) : value.toFixed(1).replace(".", ",")
}

export function fullName(person) {
  return `${person.firstName} ${person.lastName}`
}

export function initials(name) {
  return name.split(" ").map((part) => part[0]).join("").slice(0, 2).toUpperCase()
}

/** Splits "Pozovite {phone} ili {email}" and puts the given elements in place of the names in braces. */
export function fill(text, parts) {
  return text.split(/\{(\w+)\}/).map((piece, i) => (i % 2 ? parts[piece] : piece))
}
