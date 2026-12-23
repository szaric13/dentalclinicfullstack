import toast from "react-hot-toast"
import { useForm } from "../hooks/useForm.js"
import { useLanguage } from "../i18n/LanguageContext.jsx"
import { useAuth } from "../lib/AuthContext.jsx"
import { isPassword } from "../lib/validation.js"
import Button from "./Button.jsx"
import Dialog, { DialogActions } from "./Dialog.jsx"
import { PasswordField } from "./Field.jsx"
import Notice from "./Notice.jsx"
import styles from "./DialogForm.module.css"

/** The server ends every session after a change, so the user signs in again with the new password. */
export default function ChangePassword({ save, loginPath, onClose }) {
  const { t } = useLanguage()
  const { signOut } = useAuth()
  const form = useForm({
    initial: { currentPassword: "", newPassword: "" },
    validate: ({ currentPassword, newPassword }) => {
      const errors = {}
      if (!currentPassword) errors.currentPassword = t.auth.errors.password
      if (!isPassword(newPassword)) errors.newPassword = t.auth.errors.passwordShort
      return errors
    },
    onSubmit: async (values) => {
      await save(values)
      toast.success(t.patient.account.saved)
      signOut(loginPath)
    },
  })
  return (
    <Dialog title={t.patient.account.changePassword} onClose={onClose}>
      <form className={styles.form} onSubmit={form.submit} noValidate>
        <PasswordField label={t.patient.account.currentPassword} autoComplete="current-password" {...form.field("currentPassword")} />
        <PasswordField label={t.patient.account.newPassword} hint={t.auth.passwordHint} autoComplete="new-password" {...form.field("newPassword")} />
        {form.failure && <Notice kind="error">{form.failure}</Notice>}
        <DialogActions>
          <Button type="submit" busy={form.busy}>{t.patient.account.save}</Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
