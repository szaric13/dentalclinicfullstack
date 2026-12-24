import { Link, Navigate, useLocation } from "react-router-dom"
import { useForm } from "../../hooks/useForm.js"
import { useAuth } from "../../lib/AuthContext.jsx"
import { authApi } from "../../lib/services.js"
import { isEmail } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { PasswordField, TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"

export default function StaffLoginPage() {
  const { isStaff, signIn } = useAuth()
  const { state } = useLocation()
  const form = useForm({
    initial: { email: "", password: "" },
    validate: ({ email, password }) => {
      const errors = {}
      if (!isEmail(email)) errors.email = "Upišite email sa kojim je otvoren nalog."
      if (!password) errors.password = "Upišite lozinku."
      return errors
    },
    onSubmit: async ({ email, password }) => signIn(await authApi.doctorLogin(email.trim(), password), "DOCTOR"),
  })
  if (isStaff) return <Navigate to={state?.from || "/doctor/dashboard"} replace />

  return (
    <Page title="Prijava za ordinaciju" route="home" noindex>
      <AuthCard
        title="Prijava za ordinaciju"
        lead="Raspored, radno vreme i ocene pacijenata."
        footer={<>Zakazujete termin? <Link className="link" to="/login">Prijava za pacijente</Link></>}
      >
        <form onSubmit={form.submit} noValidate>
          <TextField label="Email" type="email" autoComplete="username" {...form.field("email")} />
          <PasswordField label="Lozinka" autoComplete="current-password" {...form.field("password")} />
          {form.failure && <Notice kind="error">{form.failure}</Notice>}
          <Button type="submit" busy={form.busy}>Prijavite se</Button>
          <Button variant="quiet" size="small" to="/forgot-password?role=doctor">Zaboravili ste lozinku?</Button>
        </form>
      </AuthCard>
    </Page>
  )
}
