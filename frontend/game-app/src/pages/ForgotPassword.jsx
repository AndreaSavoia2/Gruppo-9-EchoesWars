import { useState } from 'react'
import { Link } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import AuthField from '../components/AuthField'
import { authErrorText, requestPasswordReset } from '../api/auth'
import { useLanguage } from '../i18n/LanguageContext'
import '../components/AuthForm.scss'

/**
 * /forgot-password · Asks for the link to set a new password
 * (Figma "Password dimenticata" and "Password dimenticata · Email inviata").
 * After sending, the same page shows the "Link inviato" (link sent) step.
 *
 * @returns {JSX.Element}
 */
export default function ForgotPassword() {
  const { t } = useLanguage()
  const [email, setEmail] = useState('')
  const [sending, setSending] = useState(false)
  const [sent, setSent] = useState(false)
  const [error, setError] = useState(null)

  /**
   * Sends the email to the backend (also used by "Invia di nuovo").
   * @param {Event} [event] - the form submission
   * @returns {Promise<void>}
   */
  async function send(event) {
    event?.preventDefault() // the form must not reload the page
    setSending(true)
    setError(null)
    try {
      await requestPasswordReset(email.trim())
      setSent(true)
    } catch (err) {
      if (err.status === 404) setError(t('forgot.notReady'))
      else {
        const { key, values } = authErrorText(err, 'forgot.failed')
        setError(t(key, values))
      }
    } finally {
      setSending(false)
    }
  }

  // Step 2: link sent
  if (sent) {
    return (
      <AuthLayout
        variant="login"
        icon="/icons/auth/log-in.svg"
        kicker={t('forgot.sentKicker')}
        title={t('forgot.sentTitle')}
        subtitle={t('forgot.sentSubtitle', { email: email.trim() })}
      >
        <div className="auth-form">
          <p className="auth-form__info">{t('forgot.spam')}</p>
          {error && (
            <p role="alert" className="auth-form__error">
              {error}
            </p>
          )}
          <Link to="/login" className="auth-form__submit">
            {t('forgot.toLogin')}
            <img src="/icons/auth/arrow-right.svg" alt="" width="18" height="18" />
          </Link>
          <button type="button" onClick={() => send()} disabled={sending} className="auth-form__secondary">
            {sending ? t('forgot.sending') : t('forgot.again')}
          </button>
        </div>
      </AuthLayout>
    )
  }

  // Step 1: the email
  return (
    <AuthLayout
      variant="login"
      icon="/icons/auth/log-in.svg"
      kicker={t('forgot.kicker')}
      title={t('forgot.title')}
      subtitle={t('forgot.subtitle')}
    >
      <form onSubmit={send} noValidate className="auth-form">
        <p className="auth-form__note">{t('forgot.required')}</p>
        <AuthField
          id="email"
          type="email"
          label={t('login.email')}
          value={email}
          onTextChange={setEmail}
          placeholder={t('login.emailPlaceholder')}
          autoComplete="email"
        />

        {error && (
          <p role="alert" className="auth-form__error">
            {error}
          </p>
        )}

        <button type="submit" disabled={!email.trim() || sending} className="auth-form__submit">
          {sending ? t('forgot.sending') : t('forgot.submit')}
          <img src="/icons/auth/arrow-right.svg" alt="" width="18" height="18" />
        </button>
        <Link to="/login" className="auth-form__secondary">
          {t('forgot.back')}
        </Link>
      </form>

      <p className="auth-invite">
        <span className="auth-invite__question">{t('login.noAccount')}</span>
        <Link to="/register" className="auth-invite__link">
          {t('login.toRegister')}
        </Link>
      </p>
    </AuthLayout>
  )
}
