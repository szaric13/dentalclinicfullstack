import { useState } from "react"
import { useAction } from "../../hooks/useAction.js"
import { useLoad } from "../../hooks/useLoad.js"
import { formatInstant } from "../../lib/dates.js"
import { adminApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import { Empty, Panel, PanelHead } from "./Panel.jsx"
import styles from "./AuditPage.module.css"

/** The API answers with this many entries at a time. */
const PAGE_SIZE = 100
const ACTIONS = {
  LOGIN_SUCCEEDED: "Prijava",
  LOGIN_FAILED: "Neuspela prijava",
  LOGIN_BLOCKED: "Prijava blokirana zbog previše pokušaja",
  LOGOUT: "Odjava",
  SESSION_TOKEN_REUSED: "Ponovo upotrebljen stari token, sesija prekinuta",
  PATIENT_REGISTERED: "Otvoren nalog pacijenta",
  PATIENT_CHANGED: "Izmenjeni podaci pacijenta",
  EMAIL_VERIFIED: "Potvrđen email",
  PHONE_VERIFIED: "Potvrđen telefon",
  PASSWORD_RESET: "Postavljena nova lozinka",
  PASSWORD_CHANGED: "Promenjena lozinka",
  DOCTOR_CREATED: "Dodat doktor",
  DOCTOR_CHANGED: "Izmenjene oblasti doktora",
  DOCTOR_ACTIVATED: "Uključen nalog doktora",
  DOCTOR_DEACTIVATED: "Isključen nalog doktora",
  SERVICE_CREATED: "Dodata usluga",
  SERVICE_CHANGED: "Izmenjena usluga",
}
const ROLES = { PATIENT: "pacijent", DOCTOR: "doktor", ADMIN: "administrator" }

export default function AuditPage() {
  const { data: first, error, reload } = useLoad(() => adminApi.auditLog())
  const [older, setOlder] = useState([])
  const [complete, setComplete] = useState(false)
  const { busy, failure, run } = useAction()
  const entries = [...(first || []), ...older]
  const loadOlder = () =>
    run(async () => {
      const page = await adminApi.auditLog(entries.at(-1).id)
      setOlder([...older, ...page])
      setComplete(page.length < PAGE_SIZE)
    })

  return (
    <>
      <PanelHead title="Evidencija" text="Prijave i promene naloga i usluga, od najnovijih." />
      {error && <LoadError message="Evidencija trenutno ne može da se učita." onRetry={reload} />}
      {!first && !error && <Loading />}
      {first && (
        <Panel>
          {entries.length === 0 && <Empty>Još ništa nije zabeleženo.</Empty>}
          <ul className={styles.list}>
            {entries.map((entry) => (
              <li key={entry.id}>
                <span className="numbers">{formatInstant(entry.occurredAt)}</span>
                <span className={styles.action}>{ACTIONS[entry.action] ?? entry.action}</span>
                <span>
                  {[entry.actorRole && `${ROLES[entry.actorRole] ?? entry.actorRole} ${entry.actorId}`, entry.detail, entry.ipAddress]
                    .filter(Boolean)
                    .join(", ")}
                </span>
              </li>
            ))}
          </ul>
          {failure && <Notice kind="error">{failure}</Notice>}
          {!complete && entries.length >= PAGE_SIZE && (
            <Button variant="soft" size="small" busy={busy} onClick={loadOlder}>Učitajte starije</Button>
          )}
        </Panel>
      )}
    </>
  )
}
