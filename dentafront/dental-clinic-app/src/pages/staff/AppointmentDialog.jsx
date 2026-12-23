import { useState } from "react"
import toast from "react-hot-toast"
import { useAction } from "../../hooks/useAction.js"
import { useLoad } from "../../hooks/useLoad.js"
import { capitalize, clinicNow, formatInstant, formatMoment, timeOf } from "../../lib/dates.js"
import { isActive } from "../../lib/schedule.js"
import { doctorApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { TextArea } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import StatusBadge from "../../components/StatusBadge.jsx"
import PatientDialog from "./PatientDialog.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./AppointmentDialog.module.css"

const ACTIONS = {
  BOOKED: "Zakazan",
  CONFIRMED: "Potvrđen",
  RESCHEDULED: "Pomeren",
  CANCELLED: "Otkazan",
  COMPLETED: "Završen",
  NO_SHOW: "Pacijent nije došao",
  REMINDED: "Poslat podsetnik",
}
const ACTORS = { PATIENT: "pacijent", DOCTOR: "doktor", ADMIN: "administrator", SYSTEM: "automatski" }

export default function AppointmentDialog({ appointment, onClose }) {
  const { reload } = useStaffData()
  const { busy, failure, run } = useAction()
  const [cancelling, setCancelling] = useState(false)
  const [showsPatient, setShowsPatient] = useState(false)
  const [reason, setReason] = useState("")
  const started = new Date(appointment.start) <= clinicNow()

  const act = (request, message) =>
    run(async () => {
      await request()
      toast.success(message)
      await reload()
      onClose()
    })

  return (
    <Dialog wide title={appointment.patientName} onClose={onClose}>
      {showsPatient && (
        <PatientDialog
          id={appointment.patientId}
          onClose={() => setShowsPatient(false)}
          onSaved={() => {
            setShowsPatient(false)
            reload()
          }}
        />
      )}
      <div className={styles.facts}>
        <p className={styles.moment}>
          {capitalize(formatMoment(appointment.start))}<span className="numbers">–{timeOf(appointment.end)}</span>
        </p>
        <p>{appointment.serviceName}</p>
        <p className={styles.contact}>
          <a className="link numbers" href={`tel:${appointment.patientPhone}`}>{appointment.patientPhone}</a>
          <Button variant="soft" size="small" onClick={() => setShowsPatient(true)}>Podaci pacijenta</Button>
        </p>
        <p><StatusBadge status={appointment.status} /></p>
        {appointment.patientNotes && <p>Napomena: {appointment.patientNotes}</p>}
        {appointment.cancellationReason && <p>Razlog otkazivanja: {appointment.cancellationReason}</p>}
      </div>

      {cancelling && (
        <TextArea
          label="Razlog otkazivanja"
          hint="Pacijent ga vidi u obaveštenju."
          maxLength={255}
          optional
          value={reason}
          onChange={(event) => setReason(event.target.value)}
        />
      )}
      {failure && <Notice kind="error">{failure}</Notice>}
      {cancelling ? (
        <DialogActions>
          <Button
            variant="danger"
            busy={busy}
            onClick={() => act(() => doctorApi.cancel(appointment.id, reason.trim() || null), "Termin je otkazan.")}
          >
            Otkažite termin
          </Button>
          <Button variant="soft" onClick={() => setCancelling(false)}>Zadržite termin</Button>
        </DialogActions>
      ) : (
        <Actions
          appointment={appointment}
          started={started}
          busy={busy}
          onConfirm={() => act(() => doctorApi.confirm(appointment.id), "Termin je potvrđen.")}
          onNoShow={() => act(() => doctorApi.noShow(appointment.id), "Zabeleženo je da pacijent nije došao.")}
          onCancel={() => setCancelling(true)}
        />
      )}
      <History id={appointment.id} />
    </Dialog>
  )
}

function Actions({ appointment, started, busy, onConfirm, onNoShow, onCancel }) {
  if (started) {
    if (!isActive(appointment) && appointment.status !== "COMPLETED") return null
    return (
      <DialogActions>
        <Button variant="soft" busy={busy} onClick={onNoShow}>Pacijent nije došao</Button>
      </DialogActions>
    )
  }
  if (!isActive(appointment)) return null
  return (
    <DialogActions>
      {appointment.status === "SCHEDULED" && <Button busy={busy} onClick={onConfirm}>Potvrdite termin</Button>}
      <Button variant="danger" disabled={busy} onClick={onCancel}>Otkažite termin</Button>
    </DialogActions>
  )
}

function History({ id }) {
  const { data: entries } = useLoad(() => doctorApi.history(id), [id])
  if (!entries?.length) return null
  return (
    <section className={styles.history}>
      <h3>Istorija</h3>
      <ul>
        {entries.map((entry) => (
          <li key={entry.occurredAt + entry.action}>
            <span className="numbers">{formatInstant(entry.occurredAt)}</span>
            <span>
              {ACTIONS[entry.action]}, {ACTORS[entry.actor]}
              {entry.previousStart && ` (sa: ${formatMoment(entry.previousStart)})`}
            </span>
          </li>
        ))}
      </ul>
    </section>
  )
}
