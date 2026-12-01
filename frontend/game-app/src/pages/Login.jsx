import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import AuthField from '../components/AuthField'
import Notice from '../components/Notice'
import { login } from '../api/auth'
import { useLanguage } from '../i18n/LanguageContext'
import '../components/AuthForm.scss'

// Reasons for which the app sends the user back here (/login?reason=...): each one has a message
const REASONS = ['expired', 'logout', 'password']

/**
 * /login · Login with email and password (Figma "Accesso" / "Accesso · Desktop").
 * After the login the token is saved and the user goes to the Home.
 *
 * @returns {JSX.Element}
 */
export default function Login() {
  const navigate = useNavigate()
  const { t } = useLanguage()
  const [params] = useSearchParams()
  const reason = params.get('reason')
  const message = REASONS.includes(reason) ? t(`login.reason.${reason}`) : null

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [remember, setRemember] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)
  const [forgotOpen, setForgotOpen] = useState(false)

  /**
   * Sends email and password to the backend.
   * @param {Event} event - the form submission
   * @returns {Promise<void>}
   */
  async function send(event) {
    event.preventDefault() // the form must not reload the page
    setSending(true)
    setError(null)
    try {
      await login(email.trim(), password, remember)
      navigate('/', { replace: true })
    } catch (err) {
      setError(err.status === 401 ? t('login.wrong') : t('login.failed'))
      setSending(false)
    }
  }

  return (
    <AuthLayout
      variant="login"
      icon="/icons/auth/log-in.svg"
      kicker={t('login.kicker')}
      title={t('login.title')}
      subtitle={t('login.subtitle')}
    >
      {message && <Notice kind="info">{message}</Notice>}

      <form onSubmit={send} noValidate className="auth-form">
        <p className="auth-form__note">{t('login.required')}</p>
        <AuthField
          id="email"
          type="email"
          label={t('login.email')}
          value={email}
          onTextChange={setEmail}
          placeholder={t('login.emailPlaceholder')}
          autoComplete="email"
        />
        <AuthField
          id="password"
          type="password"
          label={t('login.password')}
          value={password}
          onTextChange={setPassword}
          placeholder={t('login.passwordPlaceholder')}
          autoComplete="current-password"
        />

        <label className="auth-form__check auth-form__check--remember">
          <input type="checkbox" checked={remember} onChange={(event) => setRemember(event.target.checked)} />
          {t('login.remember')}
        </label>

        {error && (
          <p role="alert" className="auth-form__error">
            {error}
          </p>
        )}

        <button type="submit" disabled={!email.trim() || !password || sending} className="auth-form__submit">
          {sending ? t('login.sending') : t('login.submit')}
          <img src="/icons/auth/arrow-right.svg" alt="" width="18" height="18" />
        </button>

        {/* The backend cannot recover a password yet: we only say so */}
        <button type="button" onClick={() => setForgotOpen(true)} className="auth-form__secondary">
          {t('login.forgot')}
        </button>
        {forgotOpen && <Notice kind="info">{t('login.forgotInfo')}</Notice>}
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
