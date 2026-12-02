import { Link } from 'react-router'
import { menuItems } from '../data/menu'
import { useLanguage } from '../i18n/LanguageContext'
import { useUser } from '../context/UserContext'
import NotificationDot from './NotificationDot'
import './SidebarNav.scss'

/**
 * Side menu: visible ONLY on desktop.
 * Hidden on mobile, visible from 1024px up: see SidebarNav.scss
 *
 * @param {object} props - the component props
 * @param {string} props.activePage - id of the current menu entry
 * @returns {JSX.Element}
 */
export default function SidebarNav({ activePage }) {
  const { t } = useLanguage()
  // notifications: e.g. { requests: 2, trades: 0 } → purple dot on Amici
  const { notifications } = useUser()
  return (
    <nav
      aria-label={t('menu.label')}
      className="sidebar-nav"
    >
      <p className="sidebar-nav__title">Echoes&apos; War</p>

      <ul className="sidebar-nav__list">
        {menuItems.map((entry) => {
          const active = entry.id === activePage
          return (
            <li key={entry.id}>
              <Link
                to={entry.path}
                aria-current={active ? 'page' : undefined}
                className={`sidebar-nav__link ${
                  active ? 'sidebar-nav__link--active' : 'sidebar-nav__link--not-active'
                }`}
              >
                {/* Small vertical bar: only on the active entry */}
                {active && <span className="sidebar-nav__label" />}
                <span className="menu-icon">
                  <img src={entry.icon} alt="" className="sidebar-nav__image" />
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
