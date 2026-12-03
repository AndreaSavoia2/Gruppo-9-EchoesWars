import { Link } from 'react-router'
import { menuItems, mobileOrder } from '../data/menu'
import { useLanguage } from '../i18n/LanguageContext'
import { useUser } from '../context/UserContext'
import NotificationDot from './NotificationDot'
import './BottomNav.scss'

/**
 * Bottom menu: visible ONLY on mobile.
 * On desktop (from 1024px) it is hidden: see BottomNav.scss
 *
 * @param {object} props - the component props
 * @param {string} props.activePage - id of the current menu entry
 * @returns {JSX.Element}
 */
export default function BottomNav({ activePage }) {
  const { t } = useLanguage()
  // notifications: e.g. { requests: 2, trades: 0 } → purple dot on Amici
  const { notifications } = useUser()
  // Put the entries back in the mobile order (Play in the middle)
  const entries = mobileOrder.map((id) => menuItems.find((entry) => entry.id === id))

  return (
    <nav
      aria-label={t('menu.label')}
      className="bottom-nav"
    >
      <ul className="bottom-nav__list">
        {entries.map((entry) => {
          const active = entry.id === activePage
          return (
            <li key={entry.id}>
              <Link
                to={entry.path}
                aria-current={active ? 'page' : undefined}
                className={`bottom-nav__link ${
                  active ? 'bottom-nav__link--active' : ''
                }`}
              >
                <span className="menu-icon">
                  <img src={entry.icon} alt="" className="bottom-nav__image" />
                  {notifications?.[entry.notification] > 0 && <NotificationDot />}
                </span>
                {t(entry.labelKey)}
              </Link>
            </li>
          )
        })}
      </ul>
    </nav>
  )
}
