import { Link } from "react-router-dom"
import styles from "./Button.module.css"

/**
 * Looks like a button; is a link when it leads somewhere (`to` inside the site, `href` outside it).
 *
 * @param variant primary, soft, quiet or danger
 * @param busy    waiting for the server; the button cannot be pressed again
 */
export default function Button({ variant = "primary", size, busy, to, href, className = "", children, ...rest }) {
  const classes = `${styles.button} ${styles[variant]} ${size ? styles[size] : ""} ${className}`
  if (to) return <Link to={to} className={classes} {...rest}>{children}</Link>
  if (href) return <a href={href} className={classes} {...rest}>{children}</a>
  return (
    <button type="button" className={classes} aria-busy={busy || undefined} {...rest} disabled={busy || rest.disabled}>
      {children}
    </button>
  )
}
