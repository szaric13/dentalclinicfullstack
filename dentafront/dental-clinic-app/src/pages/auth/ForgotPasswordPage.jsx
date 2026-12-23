import { useState } from "react"
import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { authApi } from "../../lib/services.js"
import { digitsOf, isEmail, isPhone } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"
import Segmented from "../../components/Segmented.jsx"
import styles from "./ForgotPasswordPage.module.css"

/** Patients choose between SMS and email; doctors (?role=doctor) have only their email address. */
export default function ForgotPasswordPage() {
  const { t, to } = useLanguage()
  const navigate = useNavigate()
  const { state } = useLocation()
  const [params] = useSearchParams()
  const forDoctor = params.get("role") === "doctor"
  const [method, setMethod] = useState(forDoctor ? "email" : "phone")
  const [sentTo, setSentTo] = useState(null)
  const form = useForm({
    initial: { phone: state?.phone || "", email: "" },
    validate: ({ phone, email }) => {
      if (method === "phone") return isPhone(phone) ? {} : { phone: t.auth.errors.phone }
      return isEmail(email) ? {} : { email: t.auth.errors.email }
    },
    onSubmit: async ({ phone, email }) => {
      if (method === "phone") {
        await authApi.patientResetByPhone(digitsOf(phone))
        navigate(to("resetPassword"), { state: { phone } })
        return
      }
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
          lead={forDoctor ? null : state?.existing ? t.auth.forgot.existing : t.auth.forgot.lead}
          footer={back}
        >
          {!forDoctor && !state?.existing && (
            <div className={styles.method}>
              <Segmented
                label={t.auth.forgot.method}
                options={[["phone", t.auth.forgot.byPhone], ["email", t.auth.forgot.byEmail]]}
                value={method}
                onChange={setMethod}
              />
            </div>
          )}
          <form onSubmit={form.submit} noValidate>
            {method === "phone" ? (
              <TextField label={t.auth.phone} type="tel" autoComplete="tel" {...form.field("phone")} />
            ) : (
              <TextField label={t.auth.forgot.email} type="email" autoComplete="email" {...form.field("email")} />
            )}
            {form.failure && <Notice kind="error">{form.failure}</Notice>}
            <Button type="submit" busy={form.busy}>
              {method === "phone" ? t.auth.forgot.sendCode : t.auth.forgot.sendLink}
            </Button>
          </form>
        </AuthCard>
      )}
    </Page>
  )
}
