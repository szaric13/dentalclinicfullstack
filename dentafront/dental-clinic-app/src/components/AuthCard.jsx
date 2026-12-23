import styles from "./AuthCard.module.css"

/** The frame of signing in, creating an account and everything about passwords. */
export default function AuthCard({ title, titleRef, lead, wide, footer, children }) {
  return (
    <div className={`wrap page ${styles.page}`}>
      <div className={`${styles.card} ${wide ? styles.wide : ""}`}>
        <h1 ref={titleRef} tabIndex={titleRef && -1}>{title}</h1>
        {lead && <p className={styles.lead}>{lead}</p>}
        {children}
      </div>
      {footer && <p className={styles.footer}>{footer}</p>}
    </div>
  )
}
