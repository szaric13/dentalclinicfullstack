import { useState } from "react"
import { Link, useLocation, useSearchParams } from "react-router-dom"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { authApi } from "../../lib/services.js"
import { isEmail } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"

/** Sends a link for a new password, to patients or to doctors (?role=doctor). */
export default function ForgotPasswordPage() {
  const { t, to } = useLanguage()
  const { state } = useLocation()
  const [params] = useSearchParams()
  const forDoctor = params.get("role") === "doctor"
  const [sentTo, setSentTo] = useState(null)
  const form = useForm({
    initial: { email: state?.email || "" },
    validate: ({ email }) => (isEmail(email) ? {} : { email: t.auth.errors.email }),
    onSubmit: async ({ email }) => {
      const address = email.trim()
      await (forDoctor ? authApi.doctorResetByEmail(address) : authApi.patientResetByEmail(address))
      setSentTo(address)
    },
  })

  const back = <Link className="link" to={forDoctor ? "/doctor" : to("login")}>{t.auth.forgot.back}</Link>
  return (
    <Page title={t.auth.forgot.title} route="forgotPassword" noindex>
      {sentTo ? (
        <AuthCard title={t.auth.forgot.sentTitle} lead={t.auth.forgot.sentText(sentTo)} footer={back} />
      ) : (
        <AuthCard
          title={t.auth.forgot.title}
          lead={state?.existing ? t.auth.forgot.existing : t.auth.forgot.lead}
          footer={back}
        >
          <form onSubmit={form.submit} noValidate>
            <TextField label={t.auth.forgot.email} type="email" autoComplete="email" {...form.field("email")} />
            {form.failure && <Notice kind="error">{form.failure}</Notice>}
            <Button type="submit" busy={form.busy}>{t.auth.forgot.sendLink}</Button>
          </form>
        </AuthCard>
      )}
    </Page>
  )
}
