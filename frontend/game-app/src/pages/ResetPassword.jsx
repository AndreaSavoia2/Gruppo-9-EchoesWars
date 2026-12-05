import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import AuthField from '../components/AuthField'
import PasswordRules from '../components/PasswordRules'
import { isPasswordValid } from '../utils/password'
import { authErrorText, resetPassword } from '../api/auth'
import { useLanguage } from '../i18n/LanguageContext'
import '../components/AuthForm.scss'


/**
 * /reset-password?token=... · Sets a new password (opened from the link in the email).
 * Same style as the "Password dimenticata" page.
 * After saving, the user goes to the Login page with a confirmation message.
 *
 * @returns {JSX.Element}
 */
export default function ResetPassword() {
  const navigate = useNavigate()
  const { t } = useLanguage()
  const [params] = useSearchParams()
  const token = params.get('token')

  const [password, setPassword] = useState('')
  const [repeat, setRepeat] = useState('')
  const [sending, setSending] = useState(false)
  // A link without token cannot work: we say it straight away
  const [error, setError] = useState(token ? null : t('reset.noToken'))

  // The password error appears when the user moves on to "repeat" with rules still missing
  const weak = repeat.length > 0 && !isPasswordValid(password)
  const different = repeat.length > 0 && repeat !== password
  const ready = token && isPasswordValid(password) && repeat === password

  /**
   * Sends token and new password to the backend.
   * @param {Event} event - the form submission
   * @returns {Promise<void>}
   */
  async function send(event) {
    event.preventDefault() // the form must not reload the page
    setSending(true)
    setError(null)
    try {
      await resetPassword(token, password)
      navigate('/login?reason=reset', { replace: true })
    } catch (err) {
      if (err.status === 400 || err.status === 404 || err.status === 410) setError(t('reset.invalid'))
      else {
        const { key, values } = authErrorText(err, 'reset.failed')
        setError(t(key, values))
      }
      setSending(false)
    }
  }

  return (
    <AuthLayout
      variant="login"
      icon="/icons/auth/log-in.svg"
      kicker={t('reset.kicker')}
      title={t('reset.title')}
      subtitle={t('reset.subtitle')}
    >
      <form onSubmit={send} noValidate className="auth-form">
        <p className="auth-form__note">{t('reset.required')}</p>
        <AuthField
          id="password"
          type="password"
          label={t('reset.password')}
          value={password}
          onTextChange={setPassword}
          autoComplete="new-password"
          required
          checklist={<PasswordRules password={password} />}
          error={weak ? t('password.weak') : null}
        />
        <AuthField
          id="repeat"
          type="password"
          label={t('reset.repeat')}
          value={repeat}
          onTextChange={setRepeat}
          autoComplete="new-password"
          required
          error={different ? t('register.different') : null}
        />

        {error && (
          <p role="alert" className="auth-form__error">
            {error}{' '}
            <Link to="/forgot-password" className="auth-invite__link">
              {t('reset.newLink')}
            </Link>
          </p>
        )}

        <button type="submit" disabled={!ready || sending} className="auth-form__submit">
          {sending ? t('reset.sending') : t('reset.submit')}
          <img src="/icons/auth/arrow-right.svg" alt="" width="18" height="18" />
        </button>
        <Link to="/login" className="auth-form__secondary">
          {t('forgot.back')}
        </Link>
      </form>
    </AuthLayout>
  )
}
