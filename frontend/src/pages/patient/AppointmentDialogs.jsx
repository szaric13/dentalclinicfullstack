import { useState } from "react"
import toast from "react-hot-toast"
import { Star } from "lucide-react"
import { useAction } from "../../hooks/useAction.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { capitalize, formatMoment } from "../../lib/dates.js"
import { errorCode } from "../../lib/errors.js"
import { patientApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { TextArea } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import SlotPicker from "../../components/SlotPicker.jsx"
import styles from "./AppointmentDialogs.module.css"

function Subject({ appointment }) {
  const { lang } = useLanguage()
  return (
    <p>
      <b>{appointment.serviceName}</b>
      <br />
      {capitalize(formatMoment(appointment.start, lang))}
    </p>
  )
}

export function CancelDialog({ appointment, onClose, onDone }) {
  const { t } = useLanguage()
  const { busy, failure, run } = useAction()
  const cancel = () =>
    run(async () => {
      await patientApi.cancel(appointment.id)
      toast.success(t.patient.appointments.cancelled)
      onDone()
    })
  return (
    <Dialog title={t.patient.appointments.cancelTitle} onClose={onClose}>
      <Subject appointment={appointment} />
      <p>{t.patient.appointments.cancelText}</p>
      {failure && <Notice kind="error">{failure}</Notice>}
      <DialogActions>
        <Button variant="danger" busy={busy} onClick={cancel}>{t.patient.appointments.cancelConfirm}</Button>
        <Button variant="soft" onClick={onClose}>{t.patient.appointments.keep}</Button>
      </DialogActions>
    </Dialog>
  )
}

export function RescheduleDialog({ appointment, onClose, onDone }) {
  const { t } = useLanguage()
  const { busy, failure, setFailure, run } = useAction()
  const [start, setStart] = useState(null)
  const [refresh, setRefresh] = useState(0)
  const reschedule = () =>
    run(
      async () => {
        await patientApi.reschedule(appointment.id, start)
        toast.success(t.patient.appointments.rescheduled)
        onDone()
      },
      (error) => {
        if (errorCode(error) !== "SLOT_UNAVAILABLE") return
        setStart(null)
        setRefresh(refresh + 1)
      }
    )
  return (
    <Dialog wide title={t.patient.appointments.rescheduleTitle} onClose={onClose}>
      <Subject appointment={appointment} />
      <SlotPicker
        doctorId={appointment.doctorId}
        serviceId={appointment.serviceId}
        value={start}
        onChange={(slot) => {
          setStart(slot)
          setFailure(null)
        }}
        refresh={refresh}
      />
      {failure && <Notice kind="error">{failure}</Notice>}
      <DialogActions>
        <Button busy={busy} disabled={!start} onClick={reschedule}>{t.patient.appointments.rescheduleConfirm}</Button>
      </DialogActions>
    </Dialog>
  )
}

export function ReviewDialog({ appointment, onClose, onDone }) {
  const { t } = useLanguage()
  const { busy, failure, setFailure, run } = useAction()
  const [rating, setRating] = useState(0)
  const [comment, setComment] = useState("")
  const send = (event) => {
    event.preventDefault()
    if (!rating) {
      setFailure(t.patient.appointments.ratingRequired)
      return
    }
    run(async () => {
      await patientApi.review(appointment.doctorId, {
        appointmentId: appointment.id,
        rating,
        comment: comment.trim() || null,
      })
      toast.success(t.patient.appointments.reviewed)
      onDone()
    })
  }
  return (
    <Dialog title={t.patient.appointments.reviewTitle} onClose={onClose}>
      <Subject appointment={appointment} />
      <form className={styles.form} onSubmit={send}>
        <fieldset className={styles.rating}>
          <legend className="sr-only">{t.patient.appointments.rating}</legend>
          {[1, 2, 3, 4, 5].map((n) => (
            <label key={n}>
              <input
                type="radio"
                name="rating"
                checked={rating === n}
                onChange={() => {
                  setRating(n)
                  setFailure(null)
                }}
                aria-label={t.patient.appointments.stars(n)}
              />
              <Star size={34} strokeWidth={1.4} className={n <= rating ? styles.full : ""} aria-hidden="true" />
            </label>
          ))}
        </fieldset>
        <TextArea
          label={t.patient.appointments.comment}
          hint={t.patient.appointments.commentHint}
          maxLength={2000}
          optional
          value={comment}
          onChange={(event) => setComment(event.target.value)}
        />
        {failure && <Notice kind="error">{failure}</Notice>}
        <DialogActions>
          <Button type="submit" busy={busy}>{t.patient.appointments.reviewSubmit}</Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
