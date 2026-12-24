import { Link, useNavigate, useSearchParams } from "react-router-dom"
import toast from "react-hot-toast"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { authApi } from "../../lib/services.js"
import { isPassword } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { PasswordField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"
import Page from "../../components/Page.jsx"

/** Opened from the link in an email, which carries the token. */
export default function ResetPasswordPage() {
  const { t, to } = useLanguage()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const token = params.get("token")
  const form = useForm({
    initial: { newPassword: "" },
    validate: ({ newPassword }) => (isPassword(newPassword) ? {} : { newPassword: t.auth.errors.passwordShort }),
    onSubmit: async ({ newPassword }) => {
      await authApi.setPasswordByLink(token, newPassword)
      toast.success(t.auth.reset.done)
      navigate(to("login"), { replace: true })
    },
  })

  const again = <Link className="link" to={to("forgotPassword")}>{t.auth.reset.again}</Link>
  return (
    <Page title={t.auth.reset.title} route="resetPassword" noindex>
      {token ? (
        <AuthCard title={t.auth.reset.title} lead={t.auth.reset.lead} footer={again}>
          <form onSubmit={form.submit} noValidate>
            <PasswordField label={t.auth.newPassword} hint={t.auth.passwordHint} autoComplete="new-password" {...form.field("newPassword")} />
            {form.failure && <Notice kind="error">{form.failure}</Notice>}
            <Button type="submit" busy={form.busy}>{t.auth.reset.submit}</Button>
          </form>
        </AuthCard>
      ) : (
        <AuthCard title={t.auth.reset.incomplete} lead={t.auth.reset.incompleteText} footer={again} />
      )}
    </Page>
  )
}
