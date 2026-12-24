import { useState } from "react"
import { Link } from "react-router-dom"
import { specializationsOf } from "../../lib/areas.js"
import { useAuth } from "../../lib/AuthContext.jsx"
import { fullName } from "../../lib/format.js"
import { doctorApi } from "../../lib/services.js"
import Arrow from "../../components/Arrow.jsx"
import Button from "../../components/Button.jsx"
import ChangePassword from "../../components/ChangePassword.jsx"
import { Panel, PanelHead } from "./Panel.jsx"
import { ADMIN_TABS } from "./StaffLayout.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./AccountPage.module.css"

export default function AccountPage() {
  const { isAdmin } = useAuth()
  const { profile } = useStaffData()
  const [changing, setChanging] = useState(false)
  const facts = [
    ["Ime i prezime", fullName(profile)],
    ["Oblasti", specializationsOf(profile).join(", ")],
    ["Email za prijavu", profile.email],
    ["Telefon", profile.phone],
  ].filter(([, value]) => value)
  return (
    <>
      <PanelHead title="Nalog" />
      <Panel>
        <dl className={styles.facts}>
          {facts.map(([name, value]) => <div key={name}><dt>{name}</dt><dd>{value}</dd></div>)}
        </dl>
        <Button variant="soft" size="small" onClick={() => setChanging(true)}>Promenite lozinku</Button>
      </Panel>
      {isAdmin && (
        <div className={styles.admin}>
          <Panel title="Administracija">
            <ul className={styles.links}>
              {ADMIN_TABS.map(([to, label]) => <li key={to}><Link to={to}>{label} <Arrow /></Link></li>)}
            </ul>
          </Panel>
        </div>
      )}
      {changing && <ChangePassword save={doctorApi.changePassword} loginPath="/doctor" onClose={() => setChanging(false)} />}
    </>
  )
}
