import toast from "react-hot-toast"
import { useForm } from "../../hooks/useForm.js"
import { useLoad } from "../../hooks/useLoad.js"
import { formatDate } from "../../lib/dates.js"
import { doctorApi } from "../../lib/services.js"
import { digitsOf, isEmail, isPhone } from "../../lib/validation.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { TextField } from "../../components/Field.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import dialogStyles from "../../components/DialogForm.module.css"

/** What the clinic knows about a patient, to be read and corrected. */
export default function PatientDialog({ id, onClose, onSaved }) {
  const { data: patient, error, reload } = useLoad(() => doctorApi.patient(id), [id])
  return (
    <Dialog title="Podaci pacijenta" onClose={onClose}>
      {error && <LoadError message="Podaci trenutno ne mogu da se učitaju." onRetry={reload} />}
      {!patient && !error && <Loading />}
      {patient && <PatientForm patient={patient} onSaved={onSaved} />}
    </Dialog>
  )
}

function PatientForm({ patient, onSaved }) {
  const { hasAccount } = patient
  const form = useForm({
    initial: {
      firstName: patient.firstName ?? "",
      lastName: patient.lastName ?? "",
      phone: patient.phone,
      email: patient.email ?? "",
    },
    validate: (values) => {
      const errors = {}
      if (!values.firstName.trim()) errors.firstName = "Upišite ime."
      if (!values.lastName.trim()) errors.lastName = "Upišite prezime."
      if (!isPhone(values.phone)) errors.phone = "Upišite broj telefona, 9 do 15 cifara."
      if (values.email.trim() && !isEmail(values.email)) errors.email = "Upišite email, na primer ime@primer.rs."
      return errors
    },
    onSubmit: async (values) => {
      await doctorApi.changePatient(patient.id, {
        firstName: values.firstName.trim(),
        lastName: values.lastName.trim(),
        phone: digitsOf(values.phone),
        email: values.email.trim() || null,
      })
      toast.success("Podaci su sačuvani.")
      onSaved()
    },
  })
  return (
    <form className={dialogStyles.form} onSubmit={form.submit} noValidate>
      {hasAccount && (
        <Notice>
          <p>Pacijent ima nalog na sajtu. Telefon i email služe za prijavu, pa ne mogu da se menjaju ovde.</p>
        </Notice>
      )}
      <TextField label="Ime" maxLength={100} autoComplete="off" {...form.field("firstName")} />
      <TextField label="Prezime" maxLength={100} autoComplete="off" {...form.field("lastName")} />
      <TextField label="Broj telefona" type="tel" autoComplete="off" readOnly={hasAccount} {...form.field("phone")} />
      <TextField
        label="Email"
        type="email"
        hint={hasAccount ? undefined : "Na njega stižu obaveštenja i podsetnik, a pacijent preko njega može i da otvori nalog."}
        maxLength={255}
        autoComplete="off"
        readOnly={hasAccount}
        optional={!hasAccount}
        {...form.field("email")}
      />
      {patient.dateOfBirth && <p>Datum rođenja: {formatDate(patient.dateOfBirth)}</p>}
      {patient.notes && <p>Napomena o zdravlju, koju je upisao pacijent: {patient.notes}</p>}
      {form.failure && <Notice kind="error">{form.failure}</Notice>}
      <DialogActions><Button type="submit" busy={form.busy}>Sačuvajte</Button></DialogActions>
    </form>
  )
}
