import { Link } from 'react-router'
import { menuItems, mobileOrder } from '../data/menu'
import { useLanguage } from '../i18n/LanguageContext'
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
                <img src={entry.icon} alt="" className="bottom-nav__image" />
                {t(entry.labelKey)}
              </Link>
            </li>
          )
        })}
      </ul>
    </nav>
  )
}
