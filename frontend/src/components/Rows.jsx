import styles from "./Rows.module.css"

/** The layout of long texts: the heading of every part on the left, the part itself on the right. */
export function Rows({ children }) {
  return <div className={styles.rows}>{children}</div>
}

export function Row({ id, number, title, children }) {
  return (
    <section id={id} className={styles.row}>
      <h2 className={styles.label}>
        {number && <small className="numbers" aria-hidden="true">{String(number).padStart(2, "0")}</small>}
        {title}
      </h2>
      <div className={styles.content}>{children}</div>
    </section>
  )
}

export function BulletList({ items }) {
  return (
    <ul className={styles.bullets}>
      {items.map((item) => <li key={item}>{item}</li>)}
    </ul>
  )
}
