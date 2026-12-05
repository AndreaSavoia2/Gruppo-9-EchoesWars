import { useLanguage } from '../i18n/LanguageContext'
import { MIN_PASSWORD, PASSWORD_RULES } from '../utils/password'
import './PasswordRules.scss'

/**
 * Checklist of the password rules, under the password field.
 * Every rule gets a tick as soon as it is met, while the user types.
 * The field reads this list with aria-describedby, so the screen reader says
 * which rules are met and which are missing (hidden text "fatto" / "manca").
 *
 * @param {object} props - the component props
 * @param {string} props.password - the typed password
 * @returns {JSX.Element}
 */
export default function PasswordRules({ password }) {
  const { t } = useLanguage()
  return (
    <ul className="password-rules">
      {PASSWORD_RULES.map((rule) => {
        const met = rule.test(password)
        return (
          <li key={rule.key} className={`password-rules__item ${met ? 'password-rules__item--met' : ''}`}>
            <span aria-hidden="true" className="password-rules__mark">
              {met ? '✓' : '•'}
            </span>
            {t(`password.rule.${rule.key}`, { min: MIN_PASSWORD })}
            <span className="visually-hidden"> ({t(met ? 'password.rule.met' : 'password.rule.missing')})</span>
          </li>
        )
      })}
    </ul>
  )
}
