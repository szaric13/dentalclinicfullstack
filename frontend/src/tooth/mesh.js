import { BOUNDS, distance } from "./shape.js"

const CORNERS = [[0, 0, 0], [1, 0, 0], [0, 1, 0], [1, 1, 0], [0, 0, 1], [1, 0, 1], [0, 1, 1], [1, 1, 1]]
const EDGES = [[0, 1], [2, 3], [4, 5], [6, 7], [0, 2], [1, 3], [4, 6], [5, 7], [0, 4], [1, 5], [2, 6], [3, 7]]
/** Distances are computed for whole blocks first; those far from the surface are skipped. */
const BLOCK = 4

/**
 * Turns the shape into triangles with surface nets: one vertex in every grid cell the surface passes through,
 * and a quad across every grid edge that it cuts.
 */
export function buildMesh(cellSize) {
  const origin = BOUNDS.map(([min]) => min)
  const [nx, ny, nz] = BOUNDS.map(([min, max]) => Math.ceil((max - min) / cellSize) + 1)
  const field = sample(origin, [nx, ny, nz], cellSize)
  const at = (i, j, k) => field[(k * ny + j) * nx + i]

  const positions = []
  const vertexOf = new Int32Array((nx - 1) * (ny - 1) * (nz - 1)).fill(-1)
  const cell = (i, j, k) => (k * (ny - 1) + j) * (nx - 1) + i
  const corner = new Float32Array(8)

  for (let k = 0; k < nz - 1; k++) {
    for (let j = 0; j < ny - 1; j++) {
      for (let i = 0; i < nx - 1; i++) {
        let inside = 0
        for (let c = 0; c < 8; c++) {
          corner[c] = at(i + CORNERS[c][0], j + CORNERS[c][1], k + CORNERS[c][2])
          if (corner[c] < 0) inside++
        }
        if (inside === 0 || inside === 8) continue

        const sum = [0, 0, 0]
        let crossings = 0
        for (const [a, b] of EDGES) {
          if (corner[a] < 0 === corner[b] < 0) continue
          const t = corner[a] / (corner[a] - corner[b])
          for (let axis = 0; axis < 3; axis++) {
            sum[axis] += CORNERS[a][axis] + (CORNERS[b][axis] - CORNERS[a][axis]) * t
          }
          crossings++
        }
        vertexOf[cell(i, j, k)] = positions.length / 3
        positions.push(
          origin[0] + (i + sum[0] / crossings) * cellSize,
          origin[1] + (j + sum[1] / crossings) * cellSize,
          origin[2] + (k + sum[2] / crossings) * cellSize
        )
      }
    }
  }

  const indices = []
  const quad = (a, b, c, d, flip) => {
    if (flip) indices.push(a, c, b, a, d, c)
    else indices.push(a, b, c, a, c, d)
  }
  const v = (i, j, k) => vertexOf[cell(i, j, k)]
  for (let k = 1; k < nz - 1; k++) {
    for (let j = 1; j < ny - 1; j++) {
      for (let i = 1; i < nx - 1; i++) {
        const inside = at(i, j, k) < 0
        if (inside !== at(i + 1, j, k) < 0) {
          quad(v(i, j - 1, k - 1), v(i, j, k - 1), v(i, j, k), v(i, j - 1, k), !inside)
        }
        if (inside !== at(i, j + 1, k) < 0) {
          quad(v(i - 1, j, k - 1), v(i, j, k - 1), v(i, j, k), v(i - 1, j, k), inside)
        }
        if (inside !== at(i, j, k + 1) < 0) {
          quad(v(i - 1, j - 1, k), v(i, j - 1, k), v(i, j, k), v(i - 1, j, k), !inside)
        }
      }
    }
  }

  return { ...settle(positions, cellSize), indices: Uint16Array.from(indices) }
}

function sample(origin, [nx, ny, nz], cellSize) {
  const field = new Float32Array(nx * ny * nz)
  // Half the diagonal of a block, with a margin because the blended shape is not an exact distance.
  const reach = (BLOCK * cellSize * Math.sqrt(3) * 1.8) / 2 + cellSize
  for (let k0 = 0; k0 < nz; k0 += BLOCK) {
    for (let j0 = 0; j0 < ny; j0 += BLOCK) {
      for (let i0 = 0; i0 < nx; i0 += BLOCK) {
        const middle = distance(
          origin[0] + (i0 + BLOCK / 2) * cellSize,
          origin[1] + (j0 + BLOCK / 2) * cellSize,
          origin[2] + (k0 + BLOCK / 2) * cellSize
        )
        const far = Math.abs(middle) > reach
        for (let k = k0; k < Math.min(k0 + BLOCK, nz); k++) {
          for (let j = j0; j < Math.min(j0 + BLOCK, ny); j++) {
            for (let i = i0; i < Math.min(i0 + BLOCK, nx); i++) {
              field[(k * ny + j) * nx + i] = far
                ? middle
                : distance(origin[0] + i * cellSize, origin[1] + j * cellSize, origin[2] + k * cellSize)
            }
          }
        }
      }
    }
  }
  return field
}

/** Moves the vertices onto the exact surface and takes the normals from the shape itself. */
function settle(points, cellSize) {
  const positions = Float32Array.from(points)
  const normals = new Float32Array(positions.length)
  const e = cellSize * 0.25
  for (let n = 0; n < positions.length; n += 3) {
    let x = positions[n]
    let y = positions[n + 1]
    let z = positions[n + 2]
    let gx, gy, gz
    for (let pass = 0; pass < 3; pass++) {
      gx = (distance(x + e, y, z) - distance(x - e, y, z)) / (2 * e)
      gy = (distance(x, y + e, z) - distance(x, y - e, z)) / (2 * e)
      gz = (distance(x, y, z + e) - distance(x, y, z - e)) / (2 * e)
      if (pass === 2) break
      const step = distance(x, y, z) / (gx * gx + gy * gy + gz * gz || 1)
      x -= gx * step
      y -= gy * step
      z -= gz * step
    }
    const length = Math.sqrt(gx * gx + gy * gy + gz * gz) || 1
    positions[n] = x
    positions[n + 1] = y
    positions[n + 2] = z
    normals[n] = gx / length
    normals[n + 1] = gy / length
    normals[n + 2] = gz / length
  }
  return { positions, normals }
}
