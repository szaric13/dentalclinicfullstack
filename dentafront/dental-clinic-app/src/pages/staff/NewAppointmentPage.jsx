import { useId, useMemo, useState } from "react"
import { useNavigate, useSearchParams } from "react-router-dom"
import toast from "react-hot-toast"
import { useForm } from "../../hooks/useForm.js"
import { useServices } from "../../hooks/useServices.js"
import { clinicNow, dayKey, formatDay, formatMoment } from "../../lib/dates.js"
import { errorCode } from "../../lib/errors.js"
import { formatDuration } from "../../lib/format.js"
import { freeStarts, patientsOf, takesTime } from "../../lib/schedule.js"
import { doctorApi } from "../../lib/services.js"
import { digitsOf, isEmail, isPhone } from "../../lib/validation.js"
import Button from "../../components/Button.jsx"
import { SelectField, TextArea, TextField } from "../../components/Field.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import { Empty, Panel, PanelHead } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./NewAppointmentPage.module.css"

/** For somebody who called or walked in. */
export default function NewAppointmentPage() {
  const { profile } = useStaffData()
  const { data: all, error, reload } = useServices()
  const own = (profile.specialization || "").split(",").map((name) => name.trim().toLowerCase())
  const services = all?.filter((service) => own.includes((service.specialization || "").trim().toLowerCase()))
  return (
    <>
      <PanelHead title="Novi termin" text="Za pacijenta koji je pozvao ili došao lično. Termin je odmah potvrđen." />
      {error && <LoadError message="Usluge trenutno ne mogu da se učitaju." onRetry={reload} />}
      {!all && !error && <Loading />}
      {services?.length === 0 && (
        <Panel><Empty>Nema usluga za Vašu specijalizaciju ({profile.specialization || "nije upisana"}).</Empty></Panel>
      )}
      {services?.length > 0 && <AppointmentForm services={services} />}
    </>
  )
}

function AppointmentForm({ services }) {
  const { appointments, workingHours, timeOff, closures, reload } = useStaffData()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [refused, setRefused] = useState([])
  const listId = useId()
  const patients = useMemo(() => patientsOf(appointments), [appointments])
  const today = dayKey(clinicNow())

  const form = useForm({
    initial: {
      serviceId: String(services[0].id),
      date: params.get("date") || today,
      time: params.get("time") || "",
      patientPhone: "",
      patientFirstName: "",
      patientLastName: "",
      patientEmail: "",
      patientNotes: "",
    },
    validate: (values) => {
      const errors = {}
      if (!times.includes(values.time)) errors.time = "Izaberite vreme."
      if (!isPhone(values.patientPhone)) errors.patientPhone = "Upišite broj telefona, 9 do 15 cifara."
      if (!values.patientFirstName.trim()) errors.patientFirstName = "Upišite ime."
      if (!values.patientLastName.trim()) errors.patientLastName = "Upišite prezime."
      if (values.patientEmail.trim() && !isEmail(values.patientEmail)) errors.patientEmail = "Upišite email, na primer ime@primer.rs."
      return errors
    },
    onSubmit: async ({ date, time, ...values }) => {
      const start = `${date}T${time}:00`
      try {
        await doctorApi.book({
          serviceId: Number(values.serviceId),
          startDateTime: start,
          patientPhone: digitsOf(values.patientPhone),
          patientFirstName: values.patientFirstName.trim(),
          patientLastName: values.patientLastName.trim(),
          patientEmail: values.patientEmail.trim() || null,
          patientNotes: values.patientNotes.trim() || null,
        })
      } catch (error) {
        // Taken in the meantime, or the clinic is closed on a day this doctor cannot see.
        if (errorCode(error) === "SLOT_UNAVAILABLE") {
          setRefused([...refused, start])
          form.set("time", "")
          reload()
        }
        throw error
      }
      toast.success(`Zakazano: ${formatMoment(start)}.`)
      await reload()
      navigate(`/doctor/dashboard?view=day&date=${date}`)
    },
  })

  const { serviceId, date, time } = form.values
  const service = services.find((candidate) => String(candidate.id) === serviceId)
  const busy = [...appointments.filter(takesTime), ...timeOff, ...closures]
  const times = date
    ? freeStarts(date, workingHours, busy, service.durationMinutes).filter((start) => !refused.includes(`${date}T${start}:00`))
    : []

  /** A known number fills in the rest. */
  const changePhone = (event) => {
    form.set("patientPhone", event.target.value)
    const known = patients.find((patient) => patient.phone === digitsOf(event.target.value))
    if (!known) return
    const [first, ...rest] = known.name.split(" ")
    form.set("patientFirstName", first)
    form.set("patientLastName", rest.join(" "))
  }

  return (
    <form className={styles.form} onSubmit={form.submit} noValidate>
      <Panel title="Usluga i vreme">
        <div className={styles.fields}>
          <SelectField label="Usluga" {...form.field("serviceId")}>
            {services.map((option) => (
              <option key={option.id} value={option.id}>{option.name} ({formatDuration(option.durationMinutes)})</option>
            ))}
          </SelectField>
          <TextField label="Datum" type="date" min={today} {...form.field("date")} />
          <fieldset className={styles.times}>
            <legend>Vreme{date && <span>, {formatDay(date)}</span>}</legend>
            {times.length === 0 ? (
              <Empty>{date ? "Tog dana nema slobodnog vremena za ovu uslugu." : "Izaberite datum."}</Empty>
            ) : (
              <div>
                {times.map((start) => (
                  <label key={start}>
                    <input type="radio" {...plain(form.field("time"))} value={start} checked={start === time} />
                    <span className="numbers">{start}</span>
                  </label>
                ))}
              </div>
            )}
            {form.errors.time && <p className={styles.error} role="alert">{form.errors.time}</p>}
          </fieldset>
        </div>
      </Panel>

      <Panel title="Pacijent">
        <div className={styles.fields}>
          <TextField
            label="Broj telefona"
            type="tel"
            list={listId}
            autoComplete="off"
            hint="Za pacijente koji su već bili ime se upisuje samo."
            {...form.field("patientPhone")}
            onChange={changePhone}
          />
          <datalist id={listId}>
            {patients.map((patient) => <option key={patient.phone} value={patient.phone}>{patient.name}</option>)}
          </datalist>
          <div className={styles.pair}>
            <TextField label="Ime" autoComplete="off" maxLength={100} {...form.field("patientFirstName")} />
            <TextField label="Prezime" autoComplete="off" maxLength={100} {...form.field("patientLastName")} />
          </div>
          <TextField
            label="Email"
            type="email"
            hint="Na njega stižu obaveštenja o terminu, a pacijent preko njega može i da otvori nalog na sajtu."
            autoComplete="off"
            maxLength={255}
            optional
            {...form.field("patientEmail")}
          />
          <TextArea label="Napomena" maxLength={500} optional {...form.field("patientNotes")} />
        </div>
      </Panel>

      <div className={styles.end}>
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <p aria-live="polite">{time && `${service.name}, ${formatMoment(`${date}T${time}`)}`}</p>
        <Button type="submit" busy={form.busy}>Zakažite termin</Button>
      </div>
    </form>
  )
}

const plain = ({ error: _, value: __, ...input }) => input
