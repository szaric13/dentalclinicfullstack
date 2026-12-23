import { useState } from "react"
import { Link, Navigate, useLocation } from "react-router-dom"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { useAuth } from "../../lib/AuthContext.jsx"
import { errorCode } from "../../lib/errors.js"
import { authApi } from "../../lib/services.js"
import { digitsOf, isPhone } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { PasswordField, TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import CodeStep from "./CodeStep.jsx"

export default function LoginPage() {
  const { t, to } = useLanguage()
  const { isPatient, isStaff, signIn } = useAuth()
  const { state } = useLocation()
  const [unverified, setUnverified] = useState(null)
  const form = useForm({
    initial: { phone: state?.phone || "", password: "" },
    validate: (values) => {
      const errors = {}
      if (!isPhone(values.phone)) errors.phone = t.auth.errors.phone
      if (!values.password) errors.password = t.auth.errors.password
      return errors
    },
    onSubmit: async ({ phone, password }) => {
      try {
        signIn(await authApi.patientLogin(digitsOf(phone), password), "PATIENT")
      } catch (error) {
        if (errorCode(error) !== "EMAIL_NOT_VERIFIED") throw error
        await authApi.resendCode(digitsOf(phone), password)
        setUnverified({ phone, password })
      }
    },
  })

  // Also the way out after signing in.
  if (isStaff) return <Navigate to="/doctor/dashboard" replace />
  if (isPatient) return <Navigate to={state?.from || to("appointments")} replace />

  if (unverified) {
    return (
      <Page title={t.auth.verify.title} route="login" noindex>
        <CodeStep {...unverified} onBack={() => setUnverified(null)} />
      </Page>
    )
  }

  const booking = state?.from?.startsWith(to("book"))
  return (
    <Page title={t.auth.login.title} route="login" noindex>
      <AuthCard
        title={t.auth.login.title}
        lead={booking ? t.auth.login.leadBooking : t.auth.login.lead}
        footer={
          <>
            {t.auth.login.noAccount}{" "}
            <Link className="link" to={to("register")} state={state}>{t.auth.login.register}</Link>
          </>
        }
      >
        <form onSubmit={form.submit} noValidate>
          <TextField label={t.auth.phone} type="tel" autoComplete="username" {...form.field("phone")} />
          <PasswordField label={t.auth.password} autoComplete="current-password" {...form.field("password")} />
          {form.failure && <Notice kind="error">{form.failure}</Notice>}
          <Button type="submit" busy={form.busy}>{t.auth.login.submit}</Button>
          <Button variant="quiet" size="small" to={to("forgotPassword")}>{t.auth.login.forgot}</Button>
        </form>
      </AuthCard>
    </Page>
  )
}
