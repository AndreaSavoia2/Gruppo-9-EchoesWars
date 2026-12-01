import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import Button from '../components/Button'
import Notice from '../components/Notice'
import PasswordField from '../components/PasswordField'
import { login } from '../api/auth'
import { useLanguage } from '../i18n/LanguageContext'
import './Login.scss'

// Reasons for which the app sends the user back here (/login?reason=...): each one has a message
const REASONS = ['expired', 'logout', 'password']

/**
 * /login · Login with email and password.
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
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)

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
      await login(email.trim(), password)
      navigate('/', { replace: true })
    } catch (err) {
      setError(err.status === 401 ? t('login.wrong') : t('login.failed'))
      setSending(false)
    }
  }

  return (
    <AuthLayout title={t('login.title')} subtitle={t('login.subtitle')}>
      {message && <Notice kind="info">{message}</Notice>}

      <form onSubmit={send} noValidate className="login__form">
        <div className="login__column">
          <label htmlFor="email" className="login__label">
            {t('login.email')}
          </label>
          <input
            id="email"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            autoComplete="email"
            required
            className="login__input"
          />
        </div>
        <PasswordField id="password" label={t('login.password')} value={password} onTextChange={setPassword} autocomplete="current-password" />

        {error && (
          <p role="alert" className="login__text">
            {error}
          </p>
        )}

        <Button type="submit" disabled={!email.trim() || !password || sending}>
          {sending ? t('login.sending') : t('login.submit')}
        </Button>
      </form>

      <p>
        {t('login.noAccount')}{' '}
        <Link to="/register" className="login__link">
          {t('login.toRegister')}
        </Link>
      </p>
    </AuthLayout>
  )
}
