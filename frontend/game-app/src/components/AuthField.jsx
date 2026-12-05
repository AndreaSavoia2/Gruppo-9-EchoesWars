import { useState } from 'react'
import { useLanguage } from '../i18n/LanguageContext'
import './AuthField.scss'

/**
 * A field of the Login / Register forms:
 * label, input, optional hint and error. For passwords there is the eye button
 * inside the field, to show what is being typed.
 *
 * @param {object} props - the component props
 * @param {string} props.id - id of the field (links label and messages)
 * @param {string} props.label - text above the field
 * @param {'text'|'email'|'password'} [props.type='text']
 * @param {string} props.value - typed text
 * @param {Function} props.onTextChange - called with the new text
 * @param {string} [props.placeholder]
 * @param {string} [props.autoComplete] - helps the browser suggest/save the data
 * @param {boolean} [props.required=false] - adds " *" to the label
 * @param {number} [props.maxLength]
 * @param {string} [props.hint] - help text under the field
 * @param {string|null} [props.error] - error message (red)
 * @param {React.ReactNode} [props.checklist] - list under the field (e.g. the password rules), also read by the screen reader
 * @returns {JSX.Element}
 */
export default function AuthField({
  id,
  label,
  type = 'text',
  value,
  onTextChange,
  placeholder,
  autoComplete,
  required = false,
  maxLength,
  hint,
  error,
  checklist,
}) {
  const { t } = useLanguage()
  const [visible, setVisible] = useState(false)
  const isPassword = type === 'password'
  // aria-describedby: the screen reader also reads hint and error
  const description = [hint && `${id}-hint`, checklist && `${id}-checklist`, error && `${id}-error`].filter(Boolean).join(' ') || undefined

  return (
    <div className="auth-field">
      <label htmlFor={id} className="auth-field__label">
        {label}
        {required && ' *'}
      </label>
      <div className={`auth-field__box ${error ? 'auth-field__box--error' : ''}`}>
        <input
          id={id}
          type={isPassword && visible ? 'text' : type}
          value={value}
          onChange={(event) => onTextChange(event.target.value)}
          placeholder={placeholder}
          autoComplete={autoComplete}
          maxLength={maxLength}
          aria-invalid={Boolean(error)}
          aria-describedby={description}
          className="auth-field__input"
        />
        {isPassword && (
          <button
            type="button"
            onClick={() => setVisible(!visible)}
            aria-pressed={visible}
            aria-label={t(visible ? 'password.hideLabel' : 'password.showLabel', { label: label.toLowerCase() })}
            className="auth-field__eye"
          >
            <img src="/icons/auth/eye.svg" alt="" width="19" height="19" />
          </button>
        )}
      </div>
      {hint && (
        <p id={`${id}-hint`} className="auth-field__hint">
          {hint}
        </p>
      )}
      {checklist && <div id={`${id}-checklist`}>{checklist}</div>}
      {error && (
        <p id={`${id}-error`} className="auth-field__error">
          {error}
        </p>
      )}
    </div>
  )
}
