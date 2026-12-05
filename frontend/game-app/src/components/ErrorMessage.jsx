import { useLanguage } from '../i18n/LanguageContext'
import './ErrorMessage.scss'

/**
 * Message to show when a fetch does not succeed.
 *
 * @param {object} props - the component props
 * @param {string} [props.text] - the message (default: "cannot load the data")
 * @returns {JSX.Element}
 */
export default function ErrorMessage({ text }) {
  const { t } = useLanguage()
  return (
    <p role="alert" className="error-message">
      {text ?? t('errorMessage.cannotLoad')}
    </p>
  )
}
