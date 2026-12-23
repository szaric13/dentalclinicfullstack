import { buildMesh } from "./mesh.js"

self.onmessage = ({ data }) => {
  const mesh = buildMesh(data.cellSize)
  self.postMessage(mesh, [mesh.positions.buffer, mesh.normals.buffer, mesh.indices.buffer])
}
