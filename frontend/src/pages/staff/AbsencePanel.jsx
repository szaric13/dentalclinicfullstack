import { useState } from "react"
import toast from "react-hot-toast"
import { useAction } from "../../hooks/useAction.js"
import { useForm } from "../../hooks/useForm.js"
import { addDays, clinicNow, dayKey, formatDate, formatMoment, timeOf } from "../../lib/dates.js"
import { halfHours } from "../../lib/schedule.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { SelectField, TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Segmented from "../../components/Segmented.jsx"
import { Empty, Panel } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import dialogStyles from "../../components/DialogForm.module.css"
import styles from "./AbsencePanel.module.css"

/** "24. decembar 2026." for whole days, with times otherwise. The end of a whole day is the next midnight. */
function periodText({ start, end }) {
  if (timeOf(start) !== "00:00" || timeOf(end) !== "00:00") return `${formatMoment(start)} – ${formatMoment(end)}`
  const last = addDays(dayKey(end), -1)
  return dayKey(start) === last ? formatDate(start) : `${formatDate(start)} – ${formatDate(last)}`
}

/** Periods without bookings, of one doctor or of the whole clinic. */
export default function AbsencePanel({ title, text, items, onAdd, onRemove }) {
  const { reload } = useStaffData()
  const { busy, failure, run } = useAction()
  const [adding, setAdding] = useState(false)
  const remove = (id) =>
    run(async () => {
      await onRemove(id)
      await reload()
      toast.success("Obrisano.")
    })

  return (
    <Panel
      title={title}
      text={text}
      action={<Button variant="soft" size="small" onClick={() => setAdding(true)}>Dodajte</Button>}
    >
      {failure && <Notice kind="error">{failure}</Notice>}
      {items.length === 0 ? (
        <Empty>Ništa nije upisano.</Empty>
      ) : (
        <ul className={styles.list}>
          {items.map((item) => (
            <li key={item.id}>
              <p>{periodText(item)}{item.reason && <span>{item.reason}</span>}</p>
              <Button variant="danger" size="small" disabled={busy} onClick={() => remove(item.id)} aria-label={`Obrišite: ${periodText(item)}`}>
                Obrišite
              </Button>
            </li>
          ))}
        </ul>
      )}
      {adding && (
        <AbsenceDialog
          title={title}
          onClose={() => setAdding(false)}
          onSave={async (absence) => {
            await onAdd(absence)
            await reload()
            toast.success("Sačuvano.")
            setAdding(false)
          }}
        />
      )}
    </Panel>
  )
}

function TimeField(props) {
  return (
    <SelectField {...props}>
      <option value="">–</option>
      {halfHours("08:00", "19:00").map((time) => <option key={time}>{time}</option>)}
    </SelectField>
  )
}

function AbsenceDialog({ title, onClose, onSave }) {
  const today = dayKey(clinicNow())
  const [whole, setWhole] = useState("days")
  const form = useForm({
    initial: { from: today, until: today, fromTime: "", untilTime: "", reason: "" },
    validate: ({ from, until, fromTime, untilTime }) => {
      const errors = {}
      if (!from) errors.from = "Izaberite datum."
      if (whole === "days" && (!until || until < from)) errors.until = "Poslednji dan ne može biti pre prvog."
      if (whole === "hours" && !fromTime) errors.fromTime = "Izaberite vreme."
      if (whole === "hours" && (!untilTime || untilTime <= fromTime)) errors.untilTime = "Kraj mora biti posle početka."
      return errors
    },
    onSubmit: ({ from, until, fromTime, untilTime, reason }) =>
      onSave({
        start: whole === "days" ? `${from}T00:00:00` : `${from}T${fromTime}:00`,
        end: whole === "days" ? `${addDays(until, 1)}T00:00:00` : `${from}T${untilTime}:00`,
        reason: reason.trim() || null,
      }),
  })
  return (
    <Dialog title={title} onClose={onClose}>
      <form className={dialogStyles.form} onSubmit={form.submit} noValidate>
        <Segmented label="Trajanje" options={[["days", "Celi dani"], ["hours", "Deo dana"]]} value={whole} onChange={setWhole} />
        <div className={styles.pair}>
          <TextField label={whole === "days" ? "Prvi dan" : "Datum"} type="date" min={today} {...form.field("from")} />
          {whole === "days" && <TextField label="Poslednji dan" type="date" min={form.values.from} {...form.field("until")} />}
        </div>
        {whole === "hours" && (
          <div className={styles.pair}>
            <TimeField label="Od" {...form.field("fromTime")} />
            <TimeField label="Do" {...form.field("untilTime")} />
          </div>
        )}
        <TextField label="Razlog" hint="Vidi ga samo ordinacija." maxLength={255} optional {...form.field("reason")} />
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <DialogActions><Button type="submit" busy={form.busy}>Sačuvajte</Button></DialogActions>
      </form>
    </Dialog>
  )
}
