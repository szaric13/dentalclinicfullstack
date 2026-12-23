import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom"
import toast from "react-hot-toast"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { authApi } from "../../lib/services.js"
import { digitsOf, isCode, isPassword, isPhone } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { PasswordField, TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"

/** Opened from the link in an email (?token=), or after a code was sent to a phone. */
export default function ResetPasswordPage() {
  const { t, to } = useLanguage()
  const { state } = useLocation()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const token = params.get("token")
  const form = useForm({
    initial: { phone: state?.phone || "", code: "", newPassword: "" },
    validate: (values) => {
      const errors = {}
      if (!token && !isPhone(values.phone)) errors.phone = t.auth.errors.phone
      if (!token && !isCode(values.code)) errors.code = t.auth.errors.code
      if (!isPassword(values.newPassword)) errors.newPassword = t.auth.errors.passwordShort
      return errors
    },
    onSubmit: async ({ phone, code, newPassword }) => {
      if (token) await authApi.setPasswordByLink(token, newPassword)
      else await authApi.setPasswordByCode({ phone: digitsOf(phone), code: code.trim(), newPassword })
      toast.success(t.auth.reset.done)
      navigate(to("login"), { replace: true, state: { phone } })
    },
  })

  return (
    <Page title={t.auth.reset.title} route="resetPassword" noindex>
      <AuthCard
        title={t.auth.reset.title}
        lead={token ? t.auth.reset.leadLink : t.auth.reset.leadCode}
        footer={<Link className="link" to={to("forgotPassword")}>{token ? t.auth.reset.againLink : t.auth.reset.againCode}</Link>}
      >
        <form onSubmit={form.submit} noValidate>
          {!token && (
            <>
              <TextField label={t.auth.phone} type="tel" autoComplete="username" {...form.field("phone")} />
              <TextField
                label={t.auth.code}
                hint={t.auth.codeHint}
                inputMode="numeric"
                autoComplete="one-time-code"
                maxLength={6}
                {...form.field("code")}
              />
            </>
          )}
          <PasswordField label={t.auth.newPassword} hint={t.auth.passwordHint} autoComplete="new-password" {...form.field("newPassword")} />
          {form.failure && <Notice kind="error">{form.failure}</Notice>}
          <Button type="submit" busy={form.busy}>{t.auth.reset.submit}</Button>
        </form>
      </AuthCard>
    </Page>
  )
}
