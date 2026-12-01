import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import Button from '../components/Button'
import PasswordField from '../components/PasswordField'
import { register } from '../api/auth'
import { useLanguage } from '../i18n/LanguageContext'
import './Register.scss'

// The same limits as the backend (RegisterRequest)
const MAX_USERNAME = 20
const MIN_PASSWORD = 12

/**
 * /register · Creates a new account, then logs in and goes to the welcome screens.
 *
 * @returns {JSX.Element}
 */
export default function Register() {
  const navigate = useNavigate()
  const { t } = useLanguage()
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [repeat, setRepeat] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)

  // Checks done straight away in the browser, before bothering the backend
  const tooShort = password.length > 0 && password.length < MIN_PASSWORD
  const different = repeat.length > 0 && repeat !== password
  const ready = username.trim() && email.trim() && password.length >= MIN_PASSWORD && repeat === password

  /**
   * Sends the data to the backend.
   * @param {Event} event - the form submission
   * @returns {Promise<void>}
   */
  async function send(event) {
    event.preventDefault() // the form must not reload the page
    setSending(true)
    setError(null)
    try {
      await register(username.trim(), email.trim(), password)
      navigate('/welcome', { replace: true })
    } catch (err) {
      if (err.status === 409) setError(t('register.taken'))
      else if (err.status === 400) setError(t('register.invalid'))
      else setError(t('register.failed'))
      setSending(false)
    }
  }

  return (
    <AuthLayout title={t('register.title')} subtitle={t('register.subtitle')}>
      <form onSubmit={send} noValidate className="register__form">
        <div className="register__column">
          <label htmlFor="username" className="register__label">
            {t('register.username')}
          </label>
          <input
            id="username"
            type="text"
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            maxLength={MAX_USERNAME}
            autoComplete="username"
            aria-describedby="username-hint"
            className="register__input"
          />
          <p id="username-hint" className="register__caption">
            {t('register.usernameHint', { max: MAX_USERNAME })}
          </p>
        </div>
        <div className="register__column-2">
          <label htmlFor="email" className="register__label-2">
            {t('register.email')}
          </label>
          <input
            id="email"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            autoComplete="email"
            className="register__input-2"
          />
        </div>
        <PasswordField
          id="password"
          label={t('register.password')}
          value={password}
          onTextChange={setPassword}
          autocomplete="new-password"
          hint={t('register.passwordHint', { min: MIN_PASSWORD })}
          error={tooShort ? t('register.passwordShort', { min: MIN_PASSWORD }) : null}
        />
        <PasswordField
          id="repeat"
          label={t('register.repeat')}
          value={repeat}
          onTextChange={setRepeat}
          autocomplete="new-password"
          error={different ? t('register.different') : null}
        />

        {error && (
          <p role="alert" className="register__text">
            {error}
          </p>
        )}

        <Button type="submit" disabled={!ready || sending}>
          {sending ? t('register.sending') : t('register.submit')}
        </Button>
      </form>

      <p>
        {t('register.hasAccount')}{' '}
        <Link to="/login" className="register__link">
          {t('register.toLogin')}
        </Link>
      </p>
    </AuthLayout>
  )
}
