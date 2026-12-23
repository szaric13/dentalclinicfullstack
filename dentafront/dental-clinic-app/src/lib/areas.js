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

const plain = (name) => name.trim().toLowerCase()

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

export function specializationsOf(doctor) {
  return (doctor.specialization || "").split(",").map((name) => name.trim()).filter(Boolean)
}

/** A doctor offers the services of the specializations written in their profile. */
export function offers(doctor, service) {
  const required = plain(service.specialization || "")
  return Boolean(required) && specializationsOf(doctor).some((own) => plain(own) === required)
}

/**
 * What a service or a doctor can be assigned to: the areas of the site, then those it does not describe. An area
 * keeps the name that the database already uses for it, because services and doctors meet only under the same name.
 */
export function specializationOptions(used) {
  const names = used.filter((name, i) => name && used.findIndex((other) => other && plain(other) === plain(name)) === i)
  const areaOf = (name) => areaKeyOf({ specialization: name })
  const ofSite = areas.flatMap((area) => {
    const known = names.filter((name) => areaOf(name) === area.key)
    return known.length > 0 ? known : [area.sr.name]
  })
  return [...ofSite, ...names.filter((name) => !areaOf(name))]
}
