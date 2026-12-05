import { useState } from 'react'
import { useLanguage } from '../i18n/LanguageContext'
import './PasswordField.scss'

/**
 * A password field with label, help text and error message.
 * The "Mostra" (show) button reveals what is being typed.
 *
 * @param {object} props - the component props
 * @param {string} props.id - id of the field (links label and messages)
 * @param {string} props.label - text above the field
 * @param {string} props.value - typed text
 * @param {Function} props.onTextChange - called with the new text
 * @param {string} props.autocomplete - helps the browser suggest/save the password
 * @param {string} [props.hint] - hint under the field
 * @param {string|null} [props.error] - error message (red)
 * @param {React.ReactNode} [props.checklist] - list under the field (e.g. the password rules), also read by the screen reader
 * @returns {JSX.Element}
 */
export default function PasswordField({ id, label, value, onTextChange, autocomplete, hint, error, checklist }) {
  const [visible, setVisible] = useState(false)
  const { t } = useLanguage()
  // aria-describedby: the screen reader also reads hint and error
  const description = [hint && `${id}-hint`, checklist && `${id}-checklist`, error && `${id}-error`].filter(Boolean).join(' ') || undefined

  return (
    <div className="password-field">
      <label htmlFor={id} className="password-field__label">
        {label}
      </label>
      <div className="password-field__row">
        <input
          id={id}
          type={visible ? 'text' : 'password'}
          value={value}
          onChange={(event) => onTextChange(event.target.value)}
          autoComplete={autocomplete}
          aria-invalid={Boolean(error)}
          aria-describedby={description}
          className={`password-field__input ${
            error ? 'password-field__input--error' : 'password-field__input--not-error'
          }`}
        />
        <button
          type="button"
          onClick={() => setVisible(!visible)}
          aria-pressed={visible}
          aria-label={t(visible ? 'password.hideLabel' : 'password.showLabel', { label: label.toLowerCase() })}
          className="password-field__button"
        >
          {visible ? t('password.hide') : t('password.show')}
        </button>
      </div>
      {hint && (
        <p id={`${id}-hint`} className="password-field__caption">
          {hint}
        </p>
      )}
      {checklist && <div id={`${id}-checklist`}>{checklist}</div>}
      {error && (
        <p id={`${id}-error`} className="password-field__caption-2">
          {error}
        </p>
      )}
    </div>
  )
}
