import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import AuthField from '../components/AuthField'
import Notice from '../components/Notice'
import { authErrorText, login } from '../api/auth'
import { useLanguage } from '../i18n/LanguageContext'
import '../components/AuthForm.scss'

// A simple check of the email: something@something.something (the backend checks it again)
const EMAIL_SHAPE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

// Reasons for which the app sends the user back here (/login?reason=...): each one has a message
const REASONS = ['expired', 'logout', 'password', 'reset']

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

  /**
   * Sends email and password to the backend.
   * @param {Event} event - the form submission
   * @returns {Promise<void>}
   */
  async function send(event) {
    event.preventDefault() // the form must not reload the page
    // e.g. the username written instead of the email: we say it before bothering the backend
    if (!EMAIL_SHAPE.test(email.trim())) {
      setError(t('login.invalidEmail'))
      return
    }
    setSending(true)
    setError(null)
    try {
      await login(email.trim(), password, remember)
      navigate('/', { replace: true })
    } catch (err) {
      if (err.status === 401) setError(t('login.wrong'))
      else if (err.status === 400) setError(t('login.invalidEmail'))
      else {
        const { key, values } = authErrorText(err, 'login.failed')
        setError(t(key, values))
      }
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

        <Link to="/forgot-password" className="auth-form__secondary">
          {t('login.forgot')}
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
