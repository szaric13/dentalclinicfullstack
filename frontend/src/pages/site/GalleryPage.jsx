import { useRef, useState } from "react"
import { X } from "lucide-react"
import { GALLERY } from "../../content/photos.js"
import { useModal } from "../../hooks/useModal.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import Arrow from "../../components/Arrow.jsx"
import Crumbs from "../../components/Crumbs.jsx"
import Page from "../../components/Page.jsx"
import Photo from "../../components/Photo.jsx"
import styles from "./GalleryPage.module.css"

export default function GalleryPage() {
  const { lang, t, to } = useLanguage()
  const [shown, setShown] = useState(null)
  return (
    <Page title={t.gallery.title} description={t.gallery.description} route="gallery">
      <div className="wrap page">
        <Crumbs parents={[[to("about"), t.about.title]]} current={t.gallery.title} />
        <div className={styles.head}>
          <h1 className="title">{t.gallery.title}</h1>
          <p className="soft">{t.gallery.intro}</p>
        </div>
        <ul className={styles.grid}>
          {GALLERY.map((photo, i) => (
            <li key={photo.src}>
              <button type="button" onClick={() => setShown(i)} aria-label={t.gallery.open(photo[lang])}>
                <Photo photo={photo} alt="" sizes="(max-width: 767px) 50vw, 33vw" eager={i < 2} />
              </button>
            </li>
          ))}
        </ul>
      </div>
      {shown !== null && <Viewer index={shown} onChange={setShown} />}
    </Page>
  )
}

function Viewer({ index, onChange }) {
  const { lang, t } = useLanguage()
  const ref = useModal()
  const swipeFrom = useRef(null)
  const photo = GALLERY[index]
  const move = (step) => onChange((index + step + GALLERY.length) % GALLERY.length)
  const close = () => onChange(null)

  return (
    <dialog
      ref={ref}
      className={`${styles.viewer} on-dark`}
      aria-label={t.gallery.viewer}
      onCancel={(event) => {
        event.preventDefault()
        close()
      }}
      onKeyDown={(event) => {
        if (event.key === "ArrowLeft") move(-1)
        if (event.key === "ArrowRight") move(1)
      }}
      onPointerDown={(event) => (swipeFrom.current = event.clientX)}
      onPointerUp={(event) => {
        const distance = event.clientX - swipeFrom.current
        if (event.pointerType !== "mouse" && Math.abs(distance) > 50) move(distance > 0 ? -1 : 1)
      }}
    >
      <figure className={styles.stage}>
        <Photo key={photo.src} photo={photo} alt={photo[lang]} sizes="100vw" eager draggable={false} />
        <figcaption aria-live="polite">
          <span className="numbers">{index + 1} / {GALLERY.length}</span> {photo[lang]}
        </figcaption>
      </figure>
      <button type="button" className={styles.close} onClick={close} aria-label={t.actions.close}>
        <X size={22} strokeWidth={1.75} aria-hidden="true" />
      </button>
      <button type="button" className={styles.previous} onClick={() => move(-1)} aria-label={t.gallery.previous}>
        <Arrow to="left" />
      </button>
      <button type="button" className={styles.following} onClick={() => move(1)} aria-label={t.gallery.next}>
        <Arrow />
      </button>
    </dialog>
  )
}
