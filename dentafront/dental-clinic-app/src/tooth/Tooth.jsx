import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from "react"
import poster from "../assets/tooth.webp"
import styles from "./Tooth.module.css"

/**
 * The tooth in the middle of its parent. A picture is there from the start; the live model replaces it once the
 * page has loaded, and never does where WebGL is missing.
 *
 * @param zone   the highlighted part: occlusal, front, crown, neck, roots or null
 * @param onPick called with the part that was clicked; makes the tooth interactive
 */
const Tooth = forwardRef(function Tooth({ zone = null, onPick, label }, ref) {
  const canvasRef = useRef(null)
  const rendererRef = useRef(null)
  const zoneRef = useRef(zone)
  const [ready, setReady] = useState(false)

  useImperativeHandle(ref, () => ({ turn: (angle) => rendererRef.current?.turn(angle) }), [])

  useEffect(() => {
    const canvas = canvasRef.current
    const cleanups = []
    let disposed = false

    async function begin() {
      const { createToothRenderer } = await import("./renderer.js")
      if (disposed) return
      const animate = !window.matchMedia("(prefers-reduced-motion: reduce)").matches
      const renderer = await createToothRenderer(canvas, { animate })
      if (!renderer) return
      if (disposed) {
        renderer.dispose()
        return
      }
      rendererRef.current = renderer
      renderer.highlight(zoneRef.current)

      const resize = new ResizeObserver(([entry]) => {
        renderer.resize(entry.contentRect.width, entry.contentRect.height)
      })
      resize.observe(canvas)
      const visible = new IntersectionObserver(([entry]) => (entry.isIntersecting ? renderer.start() : renderer.stop()))
      visible.observe(canvas)
      const look = (event) => {
        if (event.pointerType !== "mouse") return
        const box = canvas.getBoundingClientRect()
        const clamp = (n) => Math.max(-1, Math.min(1, n))
        renderer.lookAt(
          clamp((event.clientX - box.left - box.width / 2) / box.width),
          clamp((box.top + box.height / 2 - event.clientY) / box.height)
        )
      }
      window.addEventListener("pointermove", look, { passive: true })
      cleanups.push(() => resize.disconnect(), () => visible.disconnect(),
        () => window.removeEventListener("pointermove", look), () => renderer.dispose())
      setReady(true)
    }

    // The model is decoration: it must not compete with the page itself for the network and the processor.
    const start = () => begin().catch((error) => console.warn("The tooth model is not available", error))
    const schedule = () => (window.requestIdleCallback || setTimeout)(() => !disposed && start())
    if (document.readyState === "complete") schedule()
    else window.addEventListener("load", schedule, { once: true })

    return () => {
      disposed = true
      window.removeEventListener("load", schedule)
      cleanups.forEach((clean) => clean())
      rendererRef.current = null
    }
  }, [])

  useEffect(() => {
    zoneRef.current = zone
    rendererRef.current?.highlight(zone)
  }, [zone])

  const pointOf = (event) => {
    const box = canvasRef.current.getBoundingClientRect()
    return [((event.clientX - box.left) / box.width) * 2 - 1, 1 - ((event.clientY - box.top) / box.height) * 2]
  }

  // Everything the tooth offers is also in the list next to it, so it needs no keyboard access of its own.
  return (
    <div className={`${styles.tooth} ${ready ? styles.ready : ""}`} role="img" aria-label={label} aria-hidden={!label}>
      <img src={poster} alt="" width="900" height="900" className={styles.poster} fetchpriority="high" />
      <canvas
        ref={canvasRef}
        onClick={onPick && ((event) => onPick(rendererRef.current?.pick(...pointOf(event)) ?? null))}
        onPointerMove={
          onPick &&
          ((event) => {
            if (event.pointerType !== "mouse") return
            event.currentTarget.style.cursor = rendererRef.current?.pick(...pointOf(event)) ? "pointer" : ""
          })
        }
      />
    </div>
  )
})

export default Tooth
