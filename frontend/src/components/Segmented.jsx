import { useId } from "react"
import styles from "./Segmented.module.css"

/** A choice between a few exclusive options, all visible. @param options pairs of value and label */
export default function Segmented({ label, options, value, onChange }) {
  const name = useId()
  return (
    <fieldset className={styles.segmented}>
      <legend className="sr-only">{label}</legend>
      {options.map(([option, text]) => (
        <label key={option}>
          <input type="radio" name={name} checked={option === value} onChange={() => onChange(option)} />
          <span>{text}</span>
        </label>
      ))}
    </fieldset>
  )
}
