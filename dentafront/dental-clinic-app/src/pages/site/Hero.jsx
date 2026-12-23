import { useEffect, useRef } from "react"
import { CLINIC } from "../../content/clinic.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import Button from "../../components/Button.jsx"
import Tooth from "../../tooth/Tooth.jsx"
import styles from "./Hero.module.css"

/**
 * The tooth under a lens. Scrolling brings the lens closer until its dark glass fills the screen and becomes the
 * next section. The headline is drawn twice, navy outside the lens and ivory inside it.
 */
export default function Hero() {
  const { t, to } = useLanguage()
  const roomRef = useRef(null)
  const heroRef = useRef(null)
  const lensRef = useRef(null)
  const toothRef = useRef(null)

  useEffect(() => {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return undefined
    const room = roomRef.current
    const hero = heroRef.current
    let frame = 0
    let coverage = 1

    /** How many times larger the lens must be to reach the farthest corner of the screen. */
    const measure = () => {
      const lens = lensRef.current
      const radius = lens.offsetWidth / 2
      const x = lens.offsetLeft + radius
      const y = lens.offsetTop + radius
      const corner = Math.hypot(Math.max(x, hero.offsetWidth - x), Math.max(y, hero.offsetHeight - y))
      coverage = (corner / radius) * 1.02
      update()
    }
    const update = () => {
      frame = 0
      const distance = room.offsetHeight - hero.offsetHeight
      const progress = Math.min(1, Math.max(0, window.scrollY / distance))
      const closer = 1 - (1 - Math.min(1, progress / 0.8)) ** 2
      hero.style.setProperty("--k", (1 + (coverage - 1) * closer).toFixed(4))
      hero.style.setProperty("--p", progress.toFixed(4))
      hero.toggleAttribute("data-away", progress > 0.3)
      toothRef.current?.turn(progress * 1.6)
    }
    const schedule = () => {
      frame ||= requestAnimationFrame(update)
    }
    const observer = new ResizeObserver(measure)
    observer.observe(hero)
    window.addEventListener("scroll", schedule, { passive: true })
    return () => {
      observer.disconnect()
      window.removeEventListener("scroll", schedule)
      cancelAnimationFrame(frame)
    }
  }, [])

  const headline = (
    <p className={styles.headline}>
      {[["wide", t.home.headlineLines], ["narrow", t.home.headlineLinesNarrow]].map(([variant, lines]) => (
        <span key={variant} className={styles[variant]}>
          {lines.map((line, i) => (
            <span key={line} className={styles.line} style={{ "--i": i }}><span>{line}</span></span>
          ))}
        </span>
      ))}
    </p>
  )

  return (
    <section ref={roomRef} className={styles.room}>
      <h1 className="sr-only">{t.home.headline}</h1>
      <div ref={heroRef} className={styles.hero}>
        <div ref={lensRef} className={styles.lens} />
        <div className={styles.outside} aria-hidden="true">{headline}</div>
        <div className={styles.inside} aria-hidden="true">{headline}</div>
        <div className={styles.dusk} />
        <div className={styles.tooth}><Tooth ref={toothRef} /></div>
        <div className={styles.copy}>
          <p>{t.home.lead}</p>
          <div className={styles.actions}>
            <Button to={to("book")}>{t.actions.book}</Button>
            <Button variant="soft" href={CLINIC.phoneHref}>{t.actions.call}</Button>
          </div>
        </div>
      </div>
    </section>
  )
}
