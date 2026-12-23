/** Serbian plural with its number: 1 termin, 2 termina, 5 termina, 11 termina, 21 termin. */
export function plural(n, one, few, many) {
  const last = n % 10
  const teen = n % 100 >= 11 && n % 100 <= 14
  if (last === 1 && !teen) return `${n} ${one}`
  if (last >= 2 && last <= 4 && !teen) return `${n} ${few}`
  return `${n} ${many}`
}
