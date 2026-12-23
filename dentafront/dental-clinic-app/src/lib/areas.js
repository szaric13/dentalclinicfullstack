import areas from "../content/areas.json" with { type: "json" }

/** Beginnings of the specializations that doctors and services have in the database, per area of the site. */
const SPECIALIZATIONS = {
  diagnostics: ["dijagnost", "prevent"],
  restorative: ["restaur", "konzerv"],
  endodontics: ["endodon"],
  periodontics: ["parodon"],
  surgery: ["oralna hirurgija", "hirurg"],
  implantology: ["implant"],
  prosthodontics: ["protet", "stomatološka protet"],
  aesthetic: ["estet"],
  emergency: ["hitn"],
}

export function areaByKey(key) {
  return areas.find((area) => area.key === key)
}

/** The area a bookable service belongs to; none for specializations the site does not describe. */
export function areaKeyOf(service) {
  const specialization = (service.specialization || "").toLowerCase()
  return Object.keys(SPECIALIZATIONS).find((key) =>
    SPECIALIZATIONS[key].some((start) => specialization.startsWith(start))
  )
}
