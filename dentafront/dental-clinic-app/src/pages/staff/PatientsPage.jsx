import { useState } from "react"
import { useLoad } from "../../hooks/useLoad.js"
import { fullName } from "../../lib/format.js"
import { findPatients } from "../../lib/patients.js"
import { doctorApi } from "../../lib/services.js"
import Button from "../../components/Button.jsx"
import { TextField } from "../../components/Field.jsx"
import { LoadError, Loading } from "../../components/Notice.jsx"
import { Empty, Panel, PanelHead } from "./Panel.jsx"
import PatientDialog from "./PatientDialog.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./PatientsPage.module.css"

const SHOWN = 50

export default function PatientsPage() {
  const { reload: reloadPanel } = useStaffData()
  const { data: patients, error, reload } = useLoad(doctorApi.patients)
  const [search, setSearch] = useState("")
  const [openId, setOpenId] = useState(null)
  const found = patients && findPatients(patients, search)

  return (
    <>
      <PanelHead title="Pacijenti" text="Obaveštenja i podsetnici stižu pacijentima čiji je email upisan." />
      {error && <LoadError message="Spisak trenutno ne može da se učita." onRetry={reload} />}
      {!patients && !error && <Loading />}
      {patients?.length === 0 && <Panel><Empty>Ovde će biti svi koji zakažu termin.</Empty></Panel>}
      {patients?.length > 0 && (
        <Panel>
          <div className={styles.search}>
            <TextField
              label="Pretraga"
              hint="Ime, telefon ili email."
              type="search"
              autoComplete="off"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>
          <p role="status" className={styles.count}>
            {found.length === 0 && "Nema takvog pacijenta."}
            {found.length > SHOWN && `Prikazano je prvih ${SHOWN} od ${found.length}. Suzite pretragu.`}
          </p>
          <ul className={styles.list}>
            {found.slice(0, SHOWN).map((patient) => (
              <li key={patient.id}>
                <div>
                  <p className={styles.name}>{fullName(patient)}</p>
                  <p><a className="link numbers" href={`tel:${patient.phone}`}>{patient.phone}</a></p>
                  <p className={patient.email ? "" : styles.missing}>{patient.email ?? "Email nije upisan"}</p>
                </div>
                <Button variant="soft" size="small" onClick={() => setOpenId(patient.id)} aria-label={`Podaci: ${fullName(patient)}`}>
                  Podaci
                </Button>
              </li>
            ))}
          </ul>
        </Panel>
      )}
      {openId && (
        <PatientDialog
          id={openId}
          onClose={() => setOpenId(null)}
          onSaved={() => {
            setOpenId(null)
            reload()
            reloadPanel()
          }}
        />
      )}
    </>
  )
}
