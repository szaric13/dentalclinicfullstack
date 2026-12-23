import { useState } from "react"
import toast from "react-hot-toast"
import { Button, Card, Input } from "./ui"
import { doctorApi } from "../lib/services"
import { apiError } from "../lib/utils"

/** Changing the password ends all sessions, so onDone should sign the user out. */
export default function ChangePassword({ onDone }) {
    const [form, setForm] = useState({ currentPassword: "", newPassword: "" })
    const [saving, setSaving] = useState(false)

    const submit = async (e) => {
        e.preventDefault()
        setSaving(true)
        try {
            await doctorApi.changePassword(form)
            toast.success("Lozinka je promenjena. Prijavite se ponovo.")
            onDone()
        } catch (err) {
            toast.error(apiError(err))
        } finally {
            setSaving(false)
        }
    }

    return (
        <Card className="mb-6">
            <h3 className="font-heading text-lg font-semibold mb-3">Promena lozinke</h3>
            <form onSubmit={submit} className="grid gap-3 sm:grid-cols-2">
                <Input id="currentPassword" label="Trenutna lozinka" type="password" autoComplete="current-password" required
                       value={form.currentPassword} onChange={e => setForm({ ...form, currentPassword: e.target.value })} />
                <Input id="newPassword" label="Nova lozinka" type="password" autoComplete="new-password" required minLength={8}
                       value={form.newPassword} onChange={e => setForm({ ...form, newPassword: e.target.value })} />
                <div className="sm:col-span-2">
                    <Button type="submit" loading={saving}>Promeni lozinku</Button>
                </div>
            </form>
        </Card>
    )
}
