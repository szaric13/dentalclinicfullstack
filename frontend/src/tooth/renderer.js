import { distance, zoneAt } from "./shape.js"

const CELL_SIZE = 0.026
const ZONES = ["occlusal", "front", "crown", "neck", "roots"]
/** The resting pose: slightly from above, turned a little to the left. */
const REST = { yaw: -0.24, pitch: 0.2 }
const CAMERA_DISTANCE = 6.4
/** Half the height of what the camera sees at the tooth. */
const VIEW_HALF = 1.82
const CENTER_Y = 0.05
/** Enough for slow movement, at half the work of the usual 60 frames a second. */
const FRAME_MILLISECONDS = 1000 / 30
/** After this many late frames the device is too slow, usually without graphics hardware, and the tooth rests. */
const LATE_FRAMES = 5
/** Sharper than this is not visible on a smooth surface. */
const MAX_PIXEL_RATIO = 1.75

const VERTEX = `
attribute vec3 position;
attribute vec3 normal;
uniform mat3 rotation;
uniform float aspect;
varying vec3 vNormal;
varying vec3 vPoint;
varying vec3 vView;
void main() {
  vec3 p = rotation * (position - vec3(0., ${CENTER_Y}, 0.));
  float depth = ${CAMERA_DISTANCE.toFixed(1)} - p.z;
  float zoom = ${(CAMERA_DISTANCE / VIEW_HALF).toFixed(4)};
  gl_Position = vec4(p.x * zoom / aspect, p.y * zoom, (depth - 4.) / 5. * 2. * depth - depth, depth);
  vNormal = rotation * normal;
  vPoint = position;
  vView = vec3(-p.xy, depth);
}`

const FRAGMENT = `
precision highp float;
uniform float zones[5];
varying vec3 vNormal;
varying vec3 vPoint;
varying vec3 vView;

const vec3 KEY = vec3(-.48, .68, .56);
const vec3 BLUE = vec3(.26, .71, .9);

float glow(vec3 p) {
  float occlusal = smoothstep(.62, .82, p.y);
  float front = smoothstep(.3, .5, p.z) * smoothstep(.02, .2, p.y) * (1. - smoothstep(.66, .84, p.y));
  float crown = smoothstep(.04, .2, p.y);
  float neck = smoothstep(-.42, -.2, p.y) * (1. - smoothstep(.02, .22, p.y));
  float roots = 1. - smoothstep(-.34, -.14, p.y);
  return clamp(occlusal * zones[0] + front * zones[1] + crown * zones[2] + neck * zones[3] + roots * zones[4], 0., 1.);
}

void main() {
  vec3 n = normalize(vNormal);
  vec3 v = normalize(vView);
  float facing = max(dot(n, v), 0.);

  // Light wraps around the form, as it does in enamel; the underside picks up the cool room.
  float key = smoothstep(-.55, 1., dot(n, KEY));
  float sky = n.y * .5 + .5;
  vec3 color = mix(vec3(.43, .52, .6), vec3(.94, .955, .965), key);
  color *= mix(.8, 1.02, sky);

  // The hollow between the roots and the cooler roots themselves.
  float hollow = smoothstep(.34, .0, abs(vPoint.x)) * smoothstep(.12, -.3, vPoint.y);
  color *= 1. - .3 * hollow;
  color = mix(color, color * vec3(.86, .92, .97), smoothstep(.15, -.5, vPoint.y));

  vec3 h = normalize(KEY + v);
  float shine = max(dot(n, h), 0.);
  color += .34 * pow(shine, 190.) + .07 * pow(shine, 20.);

  float edge = pow(1. - facing, 2.6);
  color += BLUE * edge * smoothstep(-.1, .85, dot(n, normalize(vec3(.9, .12, -.1)))) * 1.05;
  color += vec3(.5, .62, .7) * edge * .18;

  float lit = glow(vPoint);
  color = mix(color, color * vec3(.36, .74, 1.) + BLUE * .2, lit * .82);

  gl_FragColor = vec4(min(color, 1.), 1.);
}`

/**
 * Draws the tooth into a canvas. Returns null where WebGL is missing.
 *
 * @param animate false for people who prefer reduced motion: the tooth then stands still and is drawn on demand
 */
export async function createToothRenderer(canvas, { animate }) {
  const gl = canvas.getContext("webgl", { alpha: true, antialias: true, powerPreference: "low-power" })
  if (!gl) return null
  const mesh = await loadMesh()
  const program = link(gl)
  gl.useProgram(program)
  upload(gl, program, "position", mesh.positions)
  upload(gl, program, "normal", mesh.normals)
  gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, gl.createBuffer())
  gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, mesh.indices, gl.STATIC_DRAW)
  gl.enable(gl.DEPTH_TEST)
  gl.enable(gl.CULL_FACE)
  const uniforms = {
    rotation: gl.getUniformLocation(program, "rotation"),
    aspect: gl.getUniformLocation(program, "aspect"),
    zones: gl.getUniformLocation(program, "zones"),
  }

  const target = { yaw: 0, pitch: 0, turn: 0, zone: null }
  const current = { yaw: 0, pitch: 0, turn: 0, zones: new Float32Array(ZONES.length) }
  let rotation = rotationOf(REST.yaw, REST.pitch)
  let frame = 0
  let running = false
  let moving = animate
  let late = 0
  let last = 0
  let sway = 0

  function draw(now) {
    const ease = moving ? 1 - Math.exp(-Math.min(now - last, 64) / 160) : 1
    last = now
    current.yaw += (target.yaw - current.yaw) * ease
    current.pitch += (target.pitch - current.pitch) * ease
    current.turn += (target.turn - current.turn) * ease
    ZONES.forEach((zone, i) => {
      current.zones[i] += ((zone === target.zone ? 1 : 0) - current.zones[i]) * ease
    })
    if (moving) sway = Math.sin(now / 2600) * 0.1
    rotation = rotationOf(REST.yaw + current.yaw + current.turn + sway, REST.pitch + current.pitch)

    gl.viewport(0, 0, canvas.width, canvas.height)
    gl.clearColor(0, 0, 0, 0)
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT)
    gl.uniformMatrix3fv(uniforms.rotation, false, rotation)
    gl.uniform1f(uniforms.aspect, canvas.width / canvas.height)
    gl.uniform1fv(uniforms.zones, current.zones)
    gl.drawElements(gl.TRIANGLES, mesh.indices.length, gl.UNSIGNED_SHORT, 0)
  }

  function loop(now) {
    const passed = now - last
    late = passed > 2 * FRAME_MILLISECONDS ? late + 1 : 0
    if (late >= LATE_FRAMES) {
      moving = false
      draw(now)
      return
    }
    // Some tolerance, because screens do not refresh at exact intervals.
    if (passed >= FRAME_MILLISECONDS - 8) draw(now)
    frame = requestAnimationFrame(loop)
  }

  const redraw = () => {
    if (!moving) draw(performance.now())
  }

  return {
    start() {
      if (running) return
      running = true
      last = performance.now()
      late = 0
      if (moving) frame = requestAnimationFrame(loop)
      else draw(last)
    },
    stop() {
      running = false
      cancelAnimationFrame(frame)
    },
    resize(width, height) {
      const ratio = Math.min(window.devicePixelRatio || 1, MAX_PIXEL_RATIO)
      canvas.width = Math.round(width * ratio)
      canvas.height = Math.round(height * ratio)
      draw(performance.now())
    },
    /** Looks towards a point given in -1..1 across the canvas. */
    lookAt(x, y) {
      if (!moving) return
      target.yaw = x * 0.42
      target.pitch = -y * 0.22
    },
    turn(angle) {
      if (moving) target.turn = angle
    },
    highlight(zone) {
      target.zone = zone
      redraw()
    },
    /** The part of the tooth under a point given in -1..1, or null beside it. */
    pick(x, y) {
      return hit(rotation, (x * canvas.width) / canvas.height, y)
    },
    dispose() {
      this.stop()
      gl.getExtension("WEBGL_lose_context")?.loseContext()
    },
  }
}

let meshPromise = null

/** Built once per visit, off the main thread. */
function loadMesh() {
  meshPromise ??= new Promise((resolve, reject) => {
    const worker = new Worker(new URL("./mesh.worker.js", import.meta.url), { type: "module" })
    worker.onmessage = ({ data }) => {
      resolve(data)
      worker.terminate()
    }
    worker.onerror = (error) => {
      meshPromise = null
      reject(error)
    }
    worker.postMessage({ cellSize: CELL_SIZE })
  })
  return meshPromise
}

function link(gl) {
  const program = gl.createProgram()
  for (const [type, source] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]]) {
    const shader = gl.createShader(type)
    gl.shaderSource(shader, source)
    gl.compileShader(shader)
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(shader))
    gl.attachShader(program, shader)
  }
  gl.linkProgram(program)
  if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(program))
  return program
}

function upload(gl, program, name, data) {
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer())
  gl.bufferData(gl.ARRAY_BUFFER, data, gl.STATIC_DRAW)
  const location = gl.getAttribLocation(program, name)
  gl.enableVertexAttribArray(location)
  gl.vertexAttribPointer(location, 3, gl.FLOAT, false, 0, 0)
}

/** Column-major: first around the vertical axis, then tilted towards the camera. */
function rotationOf(yaw, pitch) {
  const [cy, sy, cp, sp] = [Math.cos(yaw), Math.sin(yaw), Math.cos(pitch), Math.sin(pitch)]
  return [cy, sp * sy, -cp * sy, 0, cp, sp, sy, -sp * cy, cp * cy]
}

/** Follows the ray through a point of the canvas until it meets the surface. */
function hit(r, x, y) {
  const direction = normalize([x * VIEW_HALF, y * VIEW_HALF, -CAMERA_DISTANCE])
  for (let t = CAMERA_DISTANCE - 1.6, step = 0; step < 60 && t < CAMERA_DISTANCE + 1.6; step++) {
    const [px, py, pz] = [direction[0] * t, direction[1] * t, CAMERA_DISTANCE + direction[2] * t]
    // The inverse of a rotation is its transpose.
    const ox = r[0] * px + r[1] * py + r[2] * pz
    const oy = r[3] * px + r[4] * py + r[5] * pz + CENTER_Y
    const oz = r[6] * px + r[7] * py + r[8] * pz
    const d = distance(ox, oy, oz)
    if (d < 0.01) return zoneAt(ox, oy, oz)
    t += Math.max(d * 0.8, 0.01)
  }
  return null
}

function normalize([x, y, z]) {
  const length = Math.hypot(x, y, z)
  return [x / length, y / length, z / length]
}
