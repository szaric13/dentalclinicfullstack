import { useState } from "react"
import toast from "react-hot-toast"
import { useAction } from "../../hooks/useAction.js"
import { useForm } from "../../hooks/useForm.js"
import { useLoad } from "../../hooks/useLoad.js"
import { useServices } from "../../hooks/useServices.js"
import { fullName } from "../../lib/format.js"
import { adminApi } from "../../lib/services.js"
import { isEmail } from "../../lib/validation.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { TextField } from "../../components/Field.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import { Panel, PanelHead } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import dialogStyles from "../../components/DialogForm.module.css"
import styles from "./DoctorsPage.module.css"

export default function DoctorsPage() {
  const { profile } = useStaffData()
  const { data: doctors, error, reload } = useLoad(adminApi.doctors)
  const { busy, failure, run } = useAction()
  const [adding, setAdding] = useState(false)
  const setActive = (doctor, active) =>
    run(async () => {
      await adminApi.setDoctorActive(doctor.id, active)
      await reload()
      toast.success(active ? "Nalog je aktivan." : "Nalog je isključen.")
    })

  return (
    <>
      <PanelHead title="Doktori" text="Isključen doktor ne može da se prijavi i pacijenti ga ne vide.">
        <Button size="small" onClick={() => setAdding(true)}>Dodajte doktora</Button>
      </PanelHead>
      {error && <LoadError message="Spisak trenutno ne može da se učita." onRetry={reload} />}
      {!doctors && !error && <Loading />}
      {failure && <Notice kind="error">{failure}</Notice>}
      {doctors && (
        <Panel>
          <ul className={styles.list}>
            {doctors.map((doctor) => (
              <li key={doctor.id}>
                <div>
                  <p className={styles.name}>dr {fullName(doctor)}</p>
                  <p>{doctor.specialization?.split(",").join(", ")}</p>
                  <p>{[doctor.email, doctor.phone].filter(Boolean).join(", ")}</p>
                </div>
                <p className={styles.state}>
                  {[doctor.admin && "administrator", !doctor.active && "isključen"].filter(Boolean).join(", ")}
                </p>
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
              </li>
            ))}
          </ul>
        </Panel>
      )}
      {adding && (
        <DoctorDialog
          onClose={() => setAdding(false)}
          onSaved={() => {
            setAdding(false)
            reload()
          }}
        />
      )}
    </>
  )
}

function DoctorDialog({ onClose, onSaved }) {
  const { data: services } = useServices()
  const specializations = [...new Set((services || []).map((service) => service.specialization).filter(Boolean))]
  const form = useForm({
    initial: { firstName: "", lastName: "", email: "", specialization: "", phone: "" },
    validate: (values) => {
      const errors = {}
      if (!values.firstName.trim()) errors.firstName = "Upišite ime."
      if (!values.lastName.trim()) errors.lastName = "Upišite prezime."
      if (!isEmail(values.email)) errors.email = "Upišite email, na primer ime@primer.rs."
      if (!values.specialization.trim()) errors.specialization = "Upišite specijalizaciju."
      return errors
    },
    onSubmit: async (values) => {
      const trimmed = Object.fromEntries(Object.entries(values).map(([key, value]) => [key, value.trim()]))
      await adminApi.createDoctor({ ...trimmed, phone: trimmed.phone || null })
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
        <TextField
          label="Specijalizacija"
          hint={`Određuje koje usluge doktor radi. Više njih odvojite zarezom.${specializations.length ? ` Usluge postoje za: ${specializations.join(", ")}.` : ""}`}
          autoComplete="off"
          {...form.field("specialization")}
        />
        <TextField label="Telefon" type="tel" maxLength={20} autoComplete="off" optional {...form.field("phone")} />
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <DialogActions><Button type="submit" busy={form.busy}>Dodajte doktora</Button></DialogActions>
      </form>
    </Dialog>
  )
}
