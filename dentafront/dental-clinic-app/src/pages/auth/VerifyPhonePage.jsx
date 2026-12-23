import { useState } from "react"
import { Link, useLocation, useNavigate } from "react-router-dom"
import toast from "react-hot-toast"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { errorText } from "../../lib/errors.js"
import { authApi } from "../../lib/services.js"
import { digitsOf, isCode, isPhone } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"

export default function VerifyPhonePage() {
  const language = useLanguage()
  const { t, to } = language
  const { state } = useLocation()
  const navigate = useNavigate()
  const [sending, setSending] = useState(false)
  const form = useForm({
    initial: { phone: state?.phone || "", code: "" },
    validate: (values) => {
      const errors = {}
      if (!isPhone(values.phone)) errors.phone = t.auth.errors.phone
      if (!isCode(values.code)) errors.code = t.auth.errors.code
      return errors
    },
    onSubmit: async ({ phone, code }) => {
      await authApi.verifyPhone(digitsOf(phone), code.trim())
      toast.success(t.auth.verify.done)
      navigate(to("login"), { replace: true, state: { phone, from: state?.from } })
    },
  })

  const resend = async () => {
    setSending(true)
    form.setFailure(null)
    try {
      await authApi.resendCode(digitsOf(form.values.phone))
      toast.success(t.auth.verify.resent)
    } catch (error) {
      form.setFailure(errorText(error, language))
    } finally {
      setSending(false)
    }
  }

  return (
    <Page title={t.auth.verify.title} route="verifyPhone" noindex>
      <AuthCard
        title={t.auth.verify.title}
        lead={t.auth.verify.lead}
        footer={<Link className="link" to={to("login")}>{t.auth.verify.back}</Link>}
      >
        <form onSubmit={form.submit} noValidate>
          <TextField label={t.auth.phone} type="tel" autoComplete="tel" {...form.field("phone")} />
          <TextField
            label={t.auth.code}
            hint={t.auth.codeHint}
            inputMode="numeric"
            autoComplete="one-time-code"
            maxLength={6}
            {...form.field("code")}
          />
          {form.failure && <Notice kind="error">{form.failure}</Notice>}
          <Button type="submit" busy={form.busy}>{t.auth.verify.submit}</Button>
          <Button variant="quiet" size="small" busy={sending} disabled={!isPhone(form.values.phone)} onClick={resend}>
            {t.auth.verify.resend}
          </Button>
        </form>
      </AuthCard>
    </Page>
  )
}
