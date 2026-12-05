import { useState } from 'react'
import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import Button from '../components/Button'
import ErrorMessage from '../components/ErrorMessage'
import PasswordField from '../components/PasswordField'
import PasswordRules from '../components/PasswordRules'
import { changePassword } from '../api/profile'
import { useLanguage } from '../i18n/LanguageContext'
import { clearToken, goToLogin } from '../api/token'
import { translate } from '../i18n/translate'
import { MIN_PASSWORD, isPasswordValid } from '../utils/password'
import './ChangePassword.scss'

/**
 * /profile/password · Change password.
 * Asks for the current password and the new one (written twice to avoid typos).
 * After the change the backend closes all the sessions: the user has to log in again.
 *
 * @returns {JSX.Element}
 */
export default function ChangePassword() {
  const { t } = useLanguage()
  const [fields, setFields] = useState({ current: '', newPassword: '', repeat: '' })
  const [status, setStatus] = useState({ inProgress: false, error: null, isDone: false })

  // Checks done straight away in the browser, before bothering the backend
  // The password error appears when the user moves on to "repeat" with rules still missing
  const weak = fields.repeat.length > 0 && !isPasswordValid(fields.newPassword)
  const different = fields.repeat.length > 0 && fields.repeat !== fields.newPassword
  const equal = fields.newPassword.length > 0 && fields.newPassword === fields.current
  const ready =
    fields.current.length > 0 && isPasswordValid(fields.newPassword) && fields.repeat === fields.newPassword && !equal

  /**
   * Updates a form field.
   * @param {'current'|'newPassword'|'repeat'} name - which field
   * @param {string} value - the typed text
   * @returns {void}
   */
  function updateField(name, value) {
    setFields({ ...fields, [name]: value })
  }

  /**
   * Sends the password change to the backend.
   * @param {Event} event - the form submission
   * @returns {Promise<void>}
   */
  async function send(event) {
    event.preventDefault()
    if (!ready) return
    setStatus({ inProgress: true, error: null, isDone: false })
    try {
      await changePassword(fields.current, fields.newPassword)
      clearToken() // the backend closed the session: the token is no longer valid
      setStatus({ inProgress: false, error: null, isDone: true })
    } catch (error) {
      setStatus({ inProgress: false, error: errorMessage(error), isDone: false })
    }
  }

  if (status.isDone) {
    return (
      <AppLayout mobileBackground={null}>
        <div className="change-password__column">
          <PageHeader title={t('changePassword.passwordChanged')} subtitle={t('changePassword.forSafetyWeClosed')} />
          <Notice kind="success">{t('changePassword.theNewPasswordIs')}</Notice>
          <Button
            onClick={() => {
              goToLogin('password')
            }}
            className="change-password__button"
          >{t('changePassword.goToLogin')}</Button>
        </div>
      </AppLayout>
    )
  }

  return (
    <AppLayout mobileBackground={null}>
      <form onSubmit={send} noValidate className="change-password__form">
        <PageHeader title={t('changePassword.changePassword')} subtitle={t('changePassword.youNeedTheCurrent')} />
        <Link to="/profile" className="change-password__link">{t('changePassword.profile')}</Link>

        <PasswordField
          id="password-attuale"
          label={t('changePassword.currentPassword')}
          value={fields.current}
          onTextChange={(value) => updateField('current', value)}
          autocomplete="current-password"
        />
        <PasswordField
          id="password-nuova"
          label={t('changePassword.newPassword')}
          checklist={<PasswordRules password={fields.newPassword} />}
          value={fields.newPassword}
          onTextChange={(value) => updateField('newPassword', value)}
          autocomplete="new-password"
          error={
            weak
              ? t('password.weak')
              : equal
                ? t('changePassword.theNewPasswordMust')
                : null
          }
        />
        <PasswordField
          id="password-ripeti"
          label={t('changePassword.repeatTheNewPassword')}
          value={fields.repeat}
          onTextChange={(value) => updateField('repeat', value)}
          autocomplete="new-password"
          error={different ? t('changePassword.theTwoPasswordsDo') : null}
        />

        <Notice kind="info" icon="🔒">{t('changePassword.afterTheChangeYou')}</Notice>

        <Button type="submit" disabled={!ready || status.inProgress} className="change-password__button-2">
          {status.inProgress ? t('changePassword.saving') : t('changePassword.changePassword')}
        </Button>
        {status.error && <ErrorMessage text={status.error} />}
      </form>
    </AppLayout>
  )
}

/**
 * Turns the backend error into an understandable message (in the chosen language).
 * @param {Error & { status?: number }} error
 * @returns {string}
 */
function errorMessage(error) {
  if (error.status === 401) return translate('changePassword.wrongCurrent')
  if (error.status === 400 && /differ/i.test(error.message ?? '')) return translate('changePassword.theNewPasswordMust')
  if (error.status === 400) return translate('changePassword.notValid', { min: MIN_PASSWORD })
  return translate('changePassword.failed')
}
