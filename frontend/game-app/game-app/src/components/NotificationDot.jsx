import { useLanguage } from '../i18n/LanguageContext'
import './NotificationDot.scss'

/**
 * Purple dot on a menu icon: there is something new (requests, trade proposals).
 * The screen reader reads "(novità)" / "(new)".
 *
 * @returns {JSX.Element}
 */
export default function NotificationDot() {
  const { t } = useLanguage()
  return (
    <span className="notification-dot">
      <img src="/icons/notification-dot.svg" alt="" className="notification-dot__image" />
      <span className="visually-hidden"> ({t('menu.new')})</span>
    </span>
  )
}
