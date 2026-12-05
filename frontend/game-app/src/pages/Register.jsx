import { useState } from 'react'
import { Link } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import AuthField from '../components/AuthField'
import PasswordRules from '../components/PasswordRules'
import { authErrorText, register, resendVerification } from '../api/auth'
import Notice from '../components/Notice'
import { useLanguage } from '../i18n/LanguageContext'
import { PRIVACY_PAGE, TERMS_PAGE, siteLink } from '../data/site'
import { isPasswordValid } from '../utils/password'
import '../components/AuthForm.scss'

// The same limit as the backend (RegisterRequest). Password rules: utils/password.js
const MAX_USERNAME = 20

/**
 * /register · Creates a new account.
 * After sending, the same page shows the "Controlla la tua email" (check your email) step:
 * the account becomes active only after opening the link in the email (/verify-email).
 *
 * @returns {JSX.Element}
 */
export default function Register() {
  const { t, language } = useLanguage()
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [repeat, setRepeat] = useState('')
  const [accepted, setAccepted] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)
  const [sent, setSent] = useState(false)
  const [resent, setResent] = useState(false)

  // Checks done straight away in the browser, before bothering the backend
  // The password error appears when the user moves on to "repeat" with rules still missing
  const weak = repeat.length > 0 && !isPasswordValid(password)
  const different = repeat.length > 0 && repeat !== password
  const ready = username.trim() && email.trim() && isPasswordValid(password) && repeat === password && accepted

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
      setSent(true)
    } catch (err) {
      if (err.status === 409) setError(t('register.taken'))
      else if (err.status === 400) setError(t('register.invalid'))
      else {
        const { key, values } = authErrorText(err, 'register.failed')
        setError(t(key, values))
      }
    }
    setSending(false)
  }

  /**
   * Asks the backend to send the activation email again.
   * @returns {Promise<void>}
   */
  async function resend() {
    setSending(true)
    setError(null)
    try {
      await resendVerification(email.trim())
      setResent(true)
    } catch (err) {
      const { key, values } = authErrorText(err, 'verify.failed')
      setError(t(key, values))
    }
    setSending(false)
  }

  // Step 2: account created, waiting for the email check
  if (sent) {
    return (
      <AuthLayout
        variant="register"
        icon="/icons/auth/user-plus.svg"
        kicker={t('verify.sentKicker')}
        title={t('verify.sentTitle')}
        subtitle={t('verify.sentSubtitle', { email: email.trim() })}
      >
        <div className="auth-form">
          <p className="auth-form__info">{t('forgot.spam')}</p>
          {resent && <Notice kind="success">{t('verify.resent')}</Notice>}
          {error && (
            <p role="alert" className="auth-form__error">
              {error}
            </p>
          )}
          <Link to="/login" className="auth-form__submit">
            {t('forgot.toLogin')}
            <img src="/icons/auth/arrow-right.svg" alt="" width="18" height="18" />
          </Link>
          <button type="button" onClick={resend} disabled={sending} className="auth-form__secondary">
            {sending ? t('verify.sending') : t('verify.again')}
          </button>
        </div>
      </AuthLayout>
    )
  }

  // Step 1: the form
  return (
    <AuthLayout
      variant="register"
      icon="/icons/auth/user-plus.svg"
      kicker={t('register.kicker')}
      title={t('register.title')}
      subtitle={t('register.subtitle')}
    >
      <form onSubmit={send} noValidate className="auth-form">
        <p className="auth-form__note auth-form__note--large">{t('register.required')}</p>
        <AuthField
          id="username"
          label={t('register.username')}
          value={username}
          onTextChange={setUsername}
          placeholder={t('register.usernamePlaceholder')}
          autoComplete="username"
          maxLength={MAX_USERNAME}
          required
          hint={t('register.usernameHint', { max: MAX_USERNAME })}
        />
        <AuthField
          id="email"
          type="email"
          label={t('register.email')}
          value={email}
          onTextChange={setEmail}
          placeholder={t('login.emailPlaceholder')}
          autoComplete="email"
          required
        />
        <AuthField
          id="password"
          type="password"
          label={t('register.password')}
          value={password}
          onTextChange={setPassword}
          placeholder={t('register.passwordPlaceholder')}
          autoComplete="new-password"
          required
          checklist={<PasswordRules password={password} />}
          error={weak ? t('password.weak') : null}
        />
        <AuthField
          id="repeat"
          type="password"
          label={t('register.repeat')}
          value={repeat}
          onTextChange={setRepeat}
          placeholder={t('register.repeatPlaceholder')}
          autoComplete="new-password"
          required
          error={different ? t('register.different') : null}
        />

        <label className="auth-form__check auth-form__check--consent">
          <input type="checkbox" checked={accepted} onChange={(event) => setAccepted(event.target.checked)} />
          <span>
            {t('register.termsStart')}
            <a href={siteLink(TERMS_PAGE, language)} target="_blank" rel="noreferrer">
              {t('register.terms')}
            </a>
            {t('register.termsMiddle')}
            <a href={siteLink(PRIVACY_PAGE, language)} target="_blank" rel="noreferrer">
              {t('register.privacy')}
            </a>
            {t('register.termsEnd')} *
          </span>
        </label>

        {error && (
          <p role="alert" className="auth-form__error">
            {error}
          </p>
        )}

        <button type="submit" disabled={!ready || sending} className="auth-form__submit auth-form__submit--bold">
          {sending ? t('register.sending') : t('register.submit')}
          <img src="/icons/auth/arrow-right.svg" alt="" width="18" height="18" />
        </button>
      </form>

      <p className="auth-safe">
        <img src="/icons/auth/shield-check.svg" alt="" width="16" height="16" />
        {t('register.safe')}
      </p>

      <p className="auth-invite">
        <span className="auth-invite__question">{t('register.hasAccount')}</span>
        <Link to="/login" className="auth-invite__link">
          {t('register.toLogin')}
        </Link>
      </p>
    </AuthLayout>
  )
}
