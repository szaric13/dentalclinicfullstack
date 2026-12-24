import { useEffect, useRef, useState } from "react"
import toast from "react-hot-toast"
import { useAction } from "../../hooks/useAction.js"
import { useForm } from "../../hooks/useForm.js"
import { useLanguage } from "../../i18n/LanguageContext.jsx"
import { useAuth } from "../../lib/AuthContext.jsx"
import { authApi } from "../../lib/services.js"
import { digitsOf, isCode } from "../../lib/validation.js"
import AuthCard from "../../components/AuthCard.jsx"
import Button from "../../components/Button.jsx"
import { TextField } from "../../components/Field.jsx"
import Notice from "../../components/Notice.jsx"

/**
 * The end of a registration: the code from the email signs the patient in. It works only together with the
 * password, so this is a step of the forms that know it and not a page of its own.
 *
 * @param email  where the code went, if the form knows
 * @param onBack for correcting what was typed before
 */
export default function CodeStep({ phone, password, email, onBack }) {
  const { t } = useLanguage()
  const { signIn } = useAuth()
  const { busy: sending, failure: sendingFailure, run } = useAction()
  const [resent, setResent] = useState(false)
  const title = useRef(null)
  const form = useForm({
    initial: { code: "" },
    validate: ({ code }) => (isCode(code) ? {} : { code: t.auth.errors.code }),
    onSubmit: async ({ code }) => {
      const tokens = await authApi.verifyEmail(digitsOf(phone), password, code.trim())
      toast.success(t.auth.verify.done)
      signIn(tokens, "PATIENT")
    },
  })

  // The form that had the focus is gone.
  useEffect(() => title.current.focus(), [])

  const resend = () =>
    run(async () => {
      await authApi.resendCode(digitsOf(phone), password)
      setResent(true)
    })

  return (
    <AuthCard
      titleRef={title}
      title={t.auth.verify.title}
      lead={email ? t.auth.verify.lead(email) : t.auth.verify.leadUnknown}
      footer={<button type="button" className="link" onClick={onBack}>{email ? t.auth.verify.back : t.auth.forgot.back}</button>}
    >
      <form onSubmit={form.submit} noValidate>
        <TextField
          label={t.auth.code}
          hint={t.auth.codeHint}
          inputMode="numeric"
          autoComplete="one-time-code"
          maxLength={6}
          {...form.field("code")}
        />
        {(form.failure || sendingFailure) && <Notice kind="error">{form.failure || sendingFailure}</Notice>}
        <Button type="submit" busy={form.busy}>{t.auth.verify.submit}</Button>
        <Button variant="quiet" size="small" busy={sending} onClick={resend}>{t.auth.verify.resend}</Button>
        <p role="status">{resent && t.auth.verify.resent}</p>
      </form>
    </AuthCard>
  )
}
