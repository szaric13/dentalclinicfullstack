import { useState } from "react"
import toast from "react-hot-toast"
import { useAction } from "../../hooks/useAction.js"
import { useForm } from "../../hooks/useForm.js"
import { useLoad } from "../../hooks/useLoad.js"
import { specializationOptions, specializationsOf } from "../../lib/areas.js"
import { fullName } from "../../lib/format.js"
import { adminApi } from "../../lib/services.js"
import { isEmail } from "../../lib/validation.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { Checkbox, TextField } from "../../components/Field.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import { Panel, PanelHead } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import dialogStyles from "../../components/DialogForm.module.css"
import styles from "./DoctorsPage.module.css"

export default function DoctorsPage() {
  const { profile, reload: reloadPanel } = useStaffData()
  const { data, error, reload } = useLoad(async () => {
    const [doctors, services] = await Promise.all([adminApi.doctors(), adminApi.services()])
    return { doctors, services }
  })
  const { busy, failure, run } = useAction()
  const [adding, setAdding] = useState(false)
  const [assigned, setAssigned] = useState(null)
  const areas = data && specializationOptions([
    ...data.services.map((service) => service.specialization),
    ...data.doctors.flatMap(specializationsOf),
  ])
  const setActive = (doctor, active) =>
    run(async () => {
      await adminApi.setDoctorActive(doctor.id, active)
      await reload()
      toast.success(active ? "Nalog je aktivan." : "Nalog je isključen.")
    })

  return (
    <>
      <PanelHead title="Doktori" text="Isključen doktor ne može da se prijavi i pacijenti ga ne vide.">
        {data && <Button size="small" onClick={() => setAdding(true)}>Dodajte doktora</Button>}
      </PanelHead>
      {error && <LoadError message="Spisak trenutno ne može da se učita." onRetry={reload} />}
      {!data && !error && <Loading />}
      {failure && <Notice kind="error">{failure}</Notice>}
      {data && (
        <Panel>
          <ul className={styles.list}>
            {data.doctors.map((doctor) => (
              <li key={doctor.id}>
                <div>
                  <p className={styles.name}>dr {fullName(doctor)}</p>
                  <p>{specializationsOf(doctor).join(", ")}</p>
                  <p>{[doctor.email, doctor.phone].filter(Boolean).join(", ")}</p>
                </div>
                <p className={styles.state}>
                  {[doctor.admin && "administrator", !doctor.active && "isključen"].filter(Boolean).join(", ")}
                </p>
                <div className={styles.actions}>
                  <Button variant="soft" size="small" onClick={() => setAssigned(doctor)} aria-label={`Oblasti: dr ${fullName(doctor)}`}>
                    Oblasti
                  </Button>
                  {doctor.id !== profile.id && (
                    <Button
                      variant={doctor.active ? "danger" : "soft"}
                      size="small"
                      disabled={busy}
                      onClick={() => setActive(doctor, !doctor.active)}
                      aria-label={`${doctor.active ? "Isključite" : "Uključite"} nalog: dr ${fullName(doctor)}`}
                    >
                      {doctor.active ? "Isključite" : "Uključite"}
                    </Button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </Panel>
      )}
      {adding && (
        <DoctorDialog
          areas={areas}
          onClose={() => setAdding(false)}
          onSaved={() => {
            setAdding(false)
            reload()
          }}
        />
      )}
      {assigned && (
        <AreasDialog
          doctor={assigned}
          areas={areas}
          onClose={() => setAssigned(null)}
          onSaved={() => {
            setAssigned(null)
            reload()
            if (assigned.id === profile.id) reloadPanel()
          }}
        />
      )}
    </>
  )
}

/** What the form keeps about areas, checked and sent in the same way by both dialogs. */
const chosenAreas = ({ specializations, otherSpecialization }) =>
  [...new Set([...specializations, ...specializationsOf({ specialization: otherSpecialization })])]
const areaErrors = (values) => (chosenAreas(values).length === 0 ? { specializations: "Izaberite bar jednu oblast." } : {})

function AreaFields({ form, areas }) {
  const { specializations } = form.values
  const { error } = form.field("specializations")
  const toggle = (name, checked) =>
    form.set("specializations", checked ? [...specializations, name] : specializations.filter((other) => other !== name))
  return (
    <>
      <fieldset className={styles.areas}>
        <legend>Oblasti</legend>
        <p>Pacijenti kod doktora mogu da zakažu usluge iz ovih oblasti.</p>
        {areas.map((name) => (
          <Checkbox
            key={name}
            name="specializations"
            value={specializations.includes(name)}
            onChange={(event) => toggle(name, event.target.checked)}
          >
            {name}
          </Checkbox>
        ))}
        {error && <p className={styles.error} role="alert">{error}</p>}
      </fieldset>
      <TextField label="Druga oblast" maxLength={100} autoComplete="off" optional {...form.field("otherSpecialization")} />
    </>
  )
}

function AreasDialog({ doctor, areas, onClose, onSaved }) {
  const form = useForm({
    initial: { specializations: specializationsOf(doctor), otherSpecialization: "" },
    validate: areaErrors,
    onSubmit: async (values) => {
      await adminApi.changeSpecialization(doctor.id, chosenAreas(values).join(","))
      toast.success("Oblasti su sačuvane.")
      onSaved()
    },
  })
  return (
    <Dialog title={`dr ${fullName(doctor)}`} onClose={onClose}>
      <form className={dialogStyles.form} onSubmit={form.submit} noValidate>
        <AreaFields form={form} areas={areas} />
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <DialogActions><Button type="submit" busy={form.busy}>Sačuvajte</Button></DialogActions>
      </form>
    </Dialog>
  )
}

function DoctorDialog({ areas, onClose, onSaved }) {
  const form = useForm({
    initial: { firstName: "", lastName: "", email: "", specializations: [], otherSpecialization: "", phone: "" },
    validate: (values) => {
      const errors = areaErrors(values)
      if (!values.firstName.trim()) errors.firstName = "Upišite ime."
      if (!values.lastName.trim()) errors.lastName = "Upišite prezime."
      if (!isEmail(values.email)) errors.email = "Upišite email, na primer ime@primer.rs."
      return errors
    },
    onSubmit: async (values) => {
      await adminApi.createDoctor({
        firstName: values.firstName.trim(),
        lastName: values.lastName.trim(),
        email: values.email.trim(),
        specialization: chosenAreas(values).join(","),
        phone: values.phone.trim() || null,
      })
      toast.success("Doktor je dodat. Link za lozinku stiže na email.")
      onSaved()
    },
  })
  return (
    <Dialog title="Novi doktor" onClose={onClose}>
      <form className={dialogStyles.form} onSubmit={form.submit} noValidate>
        <div className={styles.pair}>
          <TextField label="Ime" maxLength={100} autoComplete="off" {...form.field("firstName")} />
          <TextField label="Prezime" maxLength={100} autoComplete="off" {...form.field("lastName")} />
        </div>
        <TextField label="Email" hint="Na njega stiže link za postavljanje lozinke." type="email" autoComplete="off" {...form.field("email")} />
        <TextField label="Telefon" type="tel" maxLength={20} autoComplete="off" optional {...form.field("phone")} />
        <AreaFields form={form} areas={areas} />
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <DialogActions><Button type="submit" busy={form.busy}>Dodajte doktora</Button></DialogActions>
      </form>
    </Dialog>
  )
}
