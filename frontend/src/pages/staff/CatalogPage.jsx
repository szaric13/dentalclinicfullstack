import { useState } from "react"
import toast from "react-hot-toast"
import { useForm } from "../../hooks/useForm.js"
import { useLoad } from "../../hooks/useLoad.js"
import { offers, specializationOptions, specializationsOf } from "../../lib/areas.js"
import { formatDuration, formatPrice, parsePrice } from "../../lib/format.js"
import { adminApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import Dialog, { DialogActions } from "../../components/Dialog.jsx"
import { Checkbox, SelectField, TextArea, TextField } from "../../components/Field.jsx"
import Notice, { LoadError, Loading } from "../../components/Notice.jsx"
import { Empty, Panel, PanelHead } from "./Panel.jsx"
import dialogStyles from "../../components/DialogForm.module.css"
import styles from "./CatalogPage.module.css"

const NEW = { name: "", description: "", durationMinutes: 30, price: null, specialization: "", active: true }

/** The services that patients can book, with their prices. */
export default function CatalogPage() {
  const { data, error, reload } = useLoad(async () => {
    const [services, doctors] = await Promise.all([adminApi.services(), adminApi.doctors()])
    return { services, doctors }
  })
  const [edited, setEdited] = useState(null)
  const working = data?.doctors.filter((doctor) => doctor.active)

  return (
    <>
      <PanelHead title="Usluge" text="Šta pacijenti mogu da zakažu na sajtu, koliko traje i koliko košta.">
        {data && <Button size="small" onClick={() => setEdited(NEW)}>Dodajte uslugu</Button>}
      </PanelHead>
      {error && <LoadError message="Usluge trenutno ne mogu da se učitaju." onRetry={reload} />}
      {!data && !error && <Loading />}
      {data && (
        <Panel>
          {data.services.length === 0 && <Empty>Još nema usluga, pa pacijenti ne mogu da zakažu termin.</Empty>}
          <ul className={styles.list}>
            {data.services.map((service) => (
              <li key={service.id} className={service.active ? "" : styles.off}>
                <div>
                  <p className={styles.name}>{service.name}</p>
                  <p>{service.specialization}</p>
                  {service.description && <p className={styles.description}>{service.description}</p>}
                  {!service.active && <p>Isključena, ne vidi se na sajtu.</p>}
                  {service.active && !working.some((doctor) => offers(doctor, service)) && (
                    <p className={styles.warning}>
                      Ne može da se zakaže: nijedan doktor nema ovu oblast. Dodajte je na strani „Doktori”.
                    </p>
                  )}
                </div>
                <p className={`${styles.facts} numbers`}>
                  <span>{formatDuration(service.durationMinutes)}</span>
                  <span>{formatPrice(service.price) ?? "Cena na upit"}</span>
                </p>
                <Button variant="soft" size="small" onClick={() => setEdited(service)} aria-label={`Izmenite: ${service.name}`}>
                  Izmenite
                </Button>
              </li>
            ))}
          </ul>
        </Panel>
      )}
      {edited && (
        <ServiceDialog
          service={edited}
          areas={specializationOptions([
            ...data.services.map((service) => service.specialization),
            ...data.doctors.flatMap(specializationsOf),
          ])}
          onClose={() => setEdited(null)}
          onSaved={() => {
            setEdited(null)
            reload()
          }}
        />
      )}
    </>
  )
}

function ServiceDialog({ service, areas, onClose, onSaved }) {
  const isNew = !service.id
  const form = useForm({
    initial: {
      name: service.name,
      description: service.description ?? "",
      specialization: service.specialization ?? "",
      durationMinutes: String(service.durationMinutes),
      price: service.price == null ? "" : String(service.price),
      active: service.active,
    },
    validate: (values) => {
      const errors = {}
      const minutes = Number(values.durationMinutes)
      if (!values.name.trim()) errors.name = "Upišite naziv."
      if (!values.specialization) errors.specialization = "Izaberite oblast."
      if (!Number.isInteger(minutes) || minutes < 5 || minutes > 480) errors.durationMinutes = "Upišite broj minuta, od 5 do 480."
      if (Number.isNaN(parsePrice(values.price))) errors.price = "Upišite ceo broj dinara, na primer 3000."
      return errors
    },
    onSubmit: async (values) => {
      const body = {
        ...values,
        name: values.name.trim(),
        description: values.description.trim() || null,
        durationMinutes: Number(values.durationMinutes),
        price: parsePrice(values.price),
      }
      await (isNew ? adminApi.createService(body) : adminApi.changeService(service.id, body))
      toast.success(isNew ? "Usluga je dodata." : "Usluga je sačuvana.")
      onSaved()
    },
  })
  return (
    <Dialog title={isNew ? "Nova usluga" : "Izmena usluge"} onClose={onClose}>
      <form className={dialogStyles.form} onSubmit={form.submit} noValidate>
        <TextField label="Naziv" maxLength={255} autoComplete="off" {...form.field("name")} />
        <SelectField label="Oblast" hint="Uslugu rade doktori koji imaju istu oblast." {...form.field("specialization")}>
          <option value="">Izaberite</option>
          {areas.map((name) => <option key={name}>{name}</option>)}
        </SelectField>
        <div className={styles.pair}>
          <TextField
            label="Trajanje u minutima"
            type="number"
            min={5}
            max={480}
            step={5}
            inputMode="numeric"
            {...form.field("durationMinutes")}
          />
          <TextField label="Cena u dinarima" inputMode="numeric" autoComplete="off" {...form.field("price")} />
        </div>
        <p className={styles.hint}>Ako cenu ostavite praznu, na sajtu piše „Cena na upit”. Već zakazani termini zadržavaju svoje trajanje.</p>
        <TextArea label="Opis" maxLength={1000} optional {...form.field("description")} />
        <Checkbox {...form.field("active")}>Usluga se vidi na sajtu i može da se zakaže</Checkbox>
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <DialogActions><Button type="submit" busy={form.busy}>Sačuvajte</Button></DialogActions>
      </form>
    </Dialog>
  )
}
