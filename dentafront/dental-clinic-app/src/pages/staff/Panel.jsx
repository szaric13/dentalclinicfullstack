import styles from "./Panel.module.css"

/** Heading of a screen, with its main controls on the right. */
export function PanelHead({ title, text, children }) {
  return (
    <div className={styles.head}>
      <div>
        <h1>{title}</h1>
        {text && <p>{text}</p>}
      </div>
      {children}
    </div>
  )
}

export function Panel({ title, text, action, children }) {
  return (
    <section className={styles.panel}>
      {title && (
        <div className={styles.panelHead}>
          <h2>{title}</h2>
          {action}
        </div>
      )}
      {text && <p className={styles.text}>{text}</p>}
      {children}
    </section>
  )
}

export function Empty({ children }) {
  return <p className={styles.empty}>{children}</p>
}
