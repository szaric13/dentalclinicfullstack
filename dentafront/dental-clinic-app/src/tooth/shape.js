/**
 * The tooth as a signed distance: negative inside, positive outside, zero on the surface.
 * One rounded block for the crown with four cusps and a dimple, blended into two tapering roots.
 */
const CROWN = { y: 0.38, half: [0.74, 0.42, 0.6], radius: 0.42, taper: 0.12 }
const CUSP = { x: 0.32, y: 0.66, z: 0.2, radius: 0.34, blend: 0.28 }
const DIMPLE = { y: 1.12, radius: 0.24, blend: 0.24 }
const ROOT = { x: 0.33, top: 0.02, tipX: 0.37, tip: -0.72, topRadius: 0.32, tipRadius: 0.2, bend: 0.03, flatten: 0.85 }
const BETWEEN_ROOTS = 0.18
const AT_NECK = 0.4

/** A box that holds the whole tooth: [min, max] per axis. */
export const BOUNDS = [[-1.1, 1.1], [-1.1, 1.2], [-1, 1]]

// Math.hypot guards against overflow, which costs several times as much as the whole square root.
const length = (x, y, z) => Math.sqrt(x * x + y * y + z * z)
const clamp01 = (t) => Math.min(1, Math.max(0, t))
export const smoothstep = (from, to, x) => {
  const t = clamp01((x - from) / (to - from))
  return t * t * (3 - 2 * t)
}

/** Union of two shapes whose seam is rounded over a width of k. */
function blend(a, b, k) {
  const h = Math.max(k * 1.5 - Math.abs(a - b), 0) / (k * 1.5)
  return Math.min(a, b) - (h * h * h * k * 1.5) / 6
}

function sphere(x, y, z, cx, cy, cz, radius) {
  return length(x - cx, y - cy, z - cz) - radius
}

function roundedBox(x, y, z, [hx, hy, hz], radius) {
  const qx = Math.abs(x) - hx + radius
  const qy = Math.abs(y) - hy + radius
  const qz = Math.abs(z) - hz + radius
  return length(Math.max(qx, 0), Math.max(qy, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, qy, qz), 0) - radius
}

const ROOT_AXIS = [ROOT.tipX - ROOT.x, ROOT.tip - ROOT.top]
const ROOT_LENGTH = Math.hypot(...ROOT_AXIS)
const SLOPE = (ROOT.topRadius - ROOT.tipRadius) / ROOT_LENGTH
const COSLOPE = Math.sqrt(1 - SLOPE * SLOPE)

/** A cone with a ball at each end; side is -1 for the left root and 1 for the right one. */
function root(x, y, z, side) {
  const t = clamp01((ROOT.top - y) / (ROOT.top - ROOT.tip))
  const px = side * x - ROOT.bend * t * t - ROOT.x
  const py = y - ROOT.top
  const pz = z * ROOT.flatten
  const along = (px * ROOT_AXIS[0] + py * ROOT_AXIS[1]) / ROOT_LENGTH
  const beside = Math.sqrt(Math.max(px * px + py * py + pz * pz - along * along, 0))
  const seam = along * COSLOPE - beside * SLOPE
  if (seam < 0) return length(beside, along, 0) - ROOT.topRadius
  if (seam > COSLOPE * ROOT_LENGTH) return length(beside, along - ROOT_LENGTH, 0) - ROOT.tipRadius
  return beside * COSLOPE + along * SLOPE - ROOT.topRadius
}

export function distance(x, y, z) {
  const taper = 1 + CROWN.taper * smoothstep(CROWN.y, CROWN.y - 0.55, y)
  let crown = roundedBox(x * taper, y - CROWN.y, z * taper, CROWN.half, CROWN.radius) / taper
  for (const sx of [-1, 1]) {
    for (const sz of [-1, 1]) {
      crown = blend(crown, sphere(x, y, z, sx * CUSP.x, CUSP.y, sz * CUSP.z, CUSP.radius), CUSP.blend)
    }
  }
  crown = -blend(-crown, sphere(x, y, z, 0, DIMPLE.y, 0, DIMPLE.radius), DIMPLE.blend)
  const roots = blend(root(x, y, z, -1), root(x, y, z, 1), BETWEEN_ROOTS)
  return blend(crown, roots, AT_NECK)
}

/** The part of the tooth at a point on its surface. Keep in step with the zone masks of the fragment shader. */
export function zoneAt(x, y, z) {
  if (y < -0.32) return "roots"
  if (y < 0.12) return "neck"
  if (y > 0.72) return "occlusal"
  return z > 0.42 ? "front" : "crown"
}
