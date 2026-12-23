import { useState } from "react"
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom"
import { CLINIC } from "../../content/clinic.js"
import { useForm } from "../../hooks/useForm.js"
import { useLoad } from "../../hooks/useLoad.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { useAuth } from "../../lib/AuthContext.jsx"
import { clinicNow, dayKey } from "../../lib/dates.js"
import { errorCode } from "../../lib/errors.js"
import { fill } from "../../lib/format.js"
import { authApi } from "../../lib/services.js"
import { digitsOf, isEmail, isPassword, isPhone } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { PasswordField, TextArea, TextField } from "../../components/Field.jsx"
import Notice, { Loading } from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import CodeStep from "./CodeStep.jsx"
import styles from "./RegisterPage.module.css"

export default function RegisterPage() {
  const { t, to } = useLanguage()
  const { state } = useLocation()
  const navigate = useNavigate()
  const { isPatient, isStaff } = useAuth()
  const { data: registration, loading } = useLoad(authApi.registration)
  const [waitingForCode, setWaitingForCode] = useState(false)
  const today = dayKey(clinicNow())
  const form = useForm({
    initial: { firstName: "", lastName: "", phone: "", email: "", dateOfBirth: "", notes: "", password: "" },
    validate: (values) => {
      const errors = {}
      if (!values.firstName.trim()) errors.firstName = t.auth.errors.firstName
      if (!values.lastName.trim()) errors.lastName = t.auth.errors.lastName
      if (!isPhone(values.phone)) errors.phone = t.auth.errors.phone
      if (!isEmail(values.email)) errors.email = t.auth.errors.email
      if (values.dateOfBirth && values.dateOfBirth >= today) errors.dateOfBirth = t.auth.errors.birthDate
      if (!isPassword(values.password)) errors.password = t.auth.errors.passwordShort
      return errors
    },
    onSubmit: async (values) => {
      try {
        await authApi.register({
          firstName: values.firstName.trim(),
          lastName: values.lastName.trim(),
          phone: digitsOf(values.phone),
          email: values.email.trim(),
          dateOfBirth: values.dateOfBirth || null,
          notes: values.notes.trim() || null,
          password: values.password,
        })
      } catch (error) {
        if (errorCode(error) !== "ACCOUNT_NOT_VERIFIED") throw error
        // The practice has booked for this patient and knows the address, so a link to it opens the account.
        navigate(to("forgotPassword"), { state: { email: values.email, existing: true } })
        return
      }
      setWaitingForCode(true)
    },
  })

  if (isStaff) return <Navigate to="/doctor/dashboard" replace />
  if (isPatient) return <Navigate to={state?.from || to("appointments")} replace />
  if (loading) return <Loading className={styles.loading} />
  if (registration && !registration.available) return <Unavailable />

  if (waitingForCode) {
    const { phone, password, email } = form.values
    return (
      <Page title={t.auth.verify.title} route="register" noindex>
        <CodeStep {...{ phone, password, email }} onBack={() => setWaitingForCode(false)} />
      </Page>
    )
  }

  return (
    <Page title={t.auth.register.title} route="register" noindex>
      <AuthCard
        wide
        title={t.auth.register.title}
        lead={t.auth.register.lead}
        footer={
          <>
            {t.auth.register.haveAccount}{" "}
            <Link className="link" to={to("login")} state={state}>{t.auth.register.login}</Link>
          </>
        }
      >
        <form onSubmit={form.submit} noValidate>
          <div className={styles.pair}>
            <TextField label={t.auth.register.firstName} autoComplete="given-name" maxLength={100} {...form.field("firstName")} />
            <TextField label={t.auth.register.lastName} autoComplete="family-name" maxLength={100} {...form.field("lastName")} />
          </div>
          <TextField label={t.auth.phone} hint={t.auth.phoneHint} type="tel" autoComplete="tel" {...form.field("phone")} />
          <TextField label={t.auth.register.email} hint={t.auth.register.emailHint} type="email" autoComplete="email" maxLength={255} {...form.field("email")} />
          <PasswordField label={t.auth.password} hint={t.auth.passwordHint} autoComplete="new-password" {...form.field("password")} />
          <TextField label={t.auth.register.birthDate} type="date" autoComplete="bday" max={today} optional {...form.field("dateOfBirth")} />
          <TextArea label={t.auth.register.notes} hint={t.auth.register.notesHint} maxLength={2000} optional {...form.field("notes")} />
          <p className={styles.privacy}>
            {fill(t.auth.register.privacy, {
              privacy: <Link key="privacy" className="link" to={to("privacy")}>{t.auth.register.privacyLink}</Link>,
            })}
          </p>
          {form.failure && <Notice kind="error">{form.failure}</Notice>}
          <Button type="submit" busy={form.busy}>{t.auth.register.submit}</Button>
        </form>
      </AuthCard>
    </Page>
  )
}

/** The practice has not set up its email yet, and without a code no account can be finished. */
function Unavailable() {
  const { t } = useLanguage()
  return (
    <Page title={t.auth.register.title} route="register" noindex>
      <AuthCard title={t.auth.register.unavailable} lead={t.auth.register.unavailableText}>
        <Button href={CLINIC.phoneHref} className={styles.call}>{t.actions.callNumber(CLINIC.phone)}</Button>
      </AuthCard>
    </Page>
  )
}
